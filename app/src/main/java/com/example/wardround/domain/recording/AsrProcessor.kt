package com.example.wardround.domain.recording

import com.example.wardround.data.local.entity.TranscriptSegmentEntity
import com.example.wardround.domain.analyzer.ConflictDetectionResult
import com.example.wardround.sdk.AsrResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque
import javax.inject.Inject
import javax.inject.Singleton

sealed class AsrProcessingEvent {
    data class TranscriptionUpdate(
        val text: String,
        val isFinal: Boolean,
        val speakerId: String? = null
    ) : AsrProcessingEvent()

    data class VoiceCommandDetected(val command: VoiceCommand) : AsrProcessingEvent()
    data class ConflictUpdated(val result: ConflictDetectionResult) : AsrProcessingEvent()
}

enum class VoiceCommand {
    NEXT_PATIENT, END_RECORDING
}

data class TranscriptLine(
    val id: String,
    val text: String,
    val speakerId: String? = null
)

data class AsrSegmentData(
    val text: String,
    val beginTimeSeconds: Float,
    val endTimeSeconds: Float,
    val conflictResult: ConflictDetectionResult
)

interface AsrProcessor {
    val processingEvents: SharedFlow<AsrProcessingEvent>
    val transcriptLines: StateFlow<List<TranscriptLine>>
    val currentSegments: List<AsrSegmentData>

    fun processAsrResult(result: AsrResult)
    fun completeSegment(): AsrSegmentData?
    fun assignSpeaker(speakerId: String, switched: Boolean = false)
    fun updateVoiceEmotion(emotion: String)
    fun updateProsody(speechRate: Double?, volume: Double?)
    fun muteFor(durationMs: Long)
    fun reset()
}

@Singleton
class AsrProcessorImpl @Inject constructor(
    private val conflictService: ConflictService
) : AsrProcessor {

    private val _processingEvents = MutableSharedFlow<AsrProcessingEvent>(
        extraBufferCapacity = 64
    )
    override val processingEvents: SharedFlow<AsrProcessingEvent> = _processingEvents.asSharedFlow()

    private val _transcriptLines = MutableStateFlow<List<TranscriptLine>>(emptyList())
    override val transcriptLines: StateFlow<List<TranscriptLine>> = _transcriptLines.asStateFlow()

    private val transcriptBuffer = mutableListOf<TranscriptLine>()
    private val pendingSpeakerIds = ArrayDeque<String>()
    private val _segments = mutableListOf<AsrSegmentData>()
    override val currentSegments: List<AsrSegmentData> get() = _segments.toList()

    private var currentSegmentStartTime = 0f
    private var currentSegmentText = StringBuilder()
    private var currentSegmentConflictResult: ConflictDetectionResult? = null
    private var currentSpeakerId: String? = null
    private var lineSeq = 0
    private var mutedUntil = 0L

    override fun processAsrResult(result: AsrResult) {
        if (System.currentTimeMillis() < mutedUntil) return
        val text = result.text

        if (result.isFinal) {
            // 语音指令检测
            when {
                text.contains("下一位") || text.contains("下一个") || text.contains("换一个") -> {
                    _processingEvents.tryEmit(AsrProcessingEvent.VoiceCommandDetected(VoiceCommand.NEXT_PATIENT))
                    return
                }
                text.contains("记录结束") || text.contains("查房结束") -> {
                    _processingEvents.tryEmit(AsrProcessingEvent.VoiceCommandDetected(VoiceCommand.END_RECORDING))
                    return
                }
            }

            if (text.isBlank()) return

            // 冲突检测：保留本段峰值，避免后续正常语句把冲突覆盖掉
            val conflictResult = conflictService.detectConflict(text, 0f)
            if (currentSegmentConflictResult == null ||
                conflictResult.tensionScore > currentSegmentConflictResult!!.tensionScore
            ) {
                currentSegmentConflictResult = conflictResult
            }
            _processingEvents.tryEmit(AsrProcessingEvent.ConflictUpdated(conflictResult))

            val existing = currentSegmentText.toString()
            val isCumulativeFinal = result.sessionFinal ||
                (existing.isNotBlank() && text.length >= existing.length && text.startsWith(existing))

            if (isCumulativeFinal) {
                // 停录时 SDK 会补发一条覆盖整段会话的 final，替换而不是追加，避免重复
                currentSegmentText.clear()
                currentSegmentText.append(text)
            } else if (existing.isNotBlank() && existing.startsWith(text)) {
                // 同句较短的修订结果，保留已有更长文本
            } else {
                currentSegmentText.append(text)
                appendTranscriptLine(text)
            }
            _processingEvents.tryEmit(
                AsrProcessingEvent.TranscriptionUpdate(text, true, currentSpeakerId)
            )
        } else {
            // SDK 的 partial 是累积文本，可能包含前面已定稿的句子；
            // 只展示最后一个句末标点之后、当前正在说的那句话。
            val displayText = currentUnfinishedSentence(text)
            _processingEvents.tryEmit(
                AsrProcessingEvent.TranscriptionUpdate(displayText, false, currentSpeakerId)
            )
        }
    }

    override fun updateVoiceEmotion(emotion: String) {
        conflictService.updateVoiceEmotion(emotion)
    }

    override fun updateProsody(speechRate: Double?, volume: Double?) {
        conflictService.updateProsody(speechRate, volume)
    }

    override fun muteFor(durationMs: Long) {
        mutedUntil = maxOf(mutedUntil, System.currentTimeMillis() + durationMs)
    }

    override fun assignSpeaker(speakerId: String, switched: Boolean) {
        currentSpeakerId = speakerId
        if (switched) {
            if (transcriptBuffer.isEmpty()) {
                pendingSpeakerIds.addLast(speakerId)
            } else {
                // 新说话人连续两句后确认切换：把这两句一起改到新说话人
                val count = minOf(2, transcriptBuffer.size)
                for (i in transcriptBuffer.size - count until transcriptBuffer.size) {
                    val line = transcriptBuffer[i]
                    transcriptBuffer[i] = line.copy(speakerId = speakerId)
                }
                pendingSpeakerIds.clear()
            }
        } else {
            val index = transcriptBuffer.indexOfLast { it.speakerId == null }
            if (index >= 0) {
                val line = transcriptBuffer[index]
                transcriptBuffer[index] = line.copy(speakerId = speakerId)
            } else {
                // speaker 事件先于 final 到达时，先缓存，下一句 final 直接使用
                pendingSpeakerIds.addLast(speakerId)
            }
        }
        _transcriptLines.value = transcriptBuffer.toList()
    }

    private fun appendTranscriptLine(text: String) {
        val speakerId = pendingSpeakerIds.pollFirst()
        val last = transcriptBuffer.lastOrNull()
        if (last != null && (text.startsWith(last.text) || last.text.startsWith(text))) {
            if (text.length >= last.text.length) {
                transcriptBuffer[transcriptBuffer.lastIndex] = last.copy(
                    text = text,
                    speakerId = speakerId ?: last.speakerId
                )
            }
        } else {
            transcriptBuffer.add(
                TranscriptLine(
                    id = "line-${lineSeq++}",
                    text = text,
                    speakerId = speakerId
                )
            )
        }
        _transcriptLines.value = transcriptBuffer.toList()
    }

    private fun currentUnfinishedSentence(text: String): String {
        var cut = -1
        for (i in text.indices) {
            if (text[i] in "。！？!?；;\n") cut = i
        }
        return if (cut >= 0) text.substring(cut + 1).trim() else text.trim()
    }

    override fun completeSegment(): AsrSegmentData? {
        if (currentSegmentText.isEmpty()) return null

        val text = currentSegmentText.toString()
        val conflictResult = currentSegmentConflictResult
            ?: conflictService.detectConflict(text, 0f)

        val segment = AsrSegmentData(
            text = text,
            beginTimeSeconds = currentSegmentStartTime,
            endTimeSeconds = currentSegmentStartTime + 10f,
            conflictResult = conflictResult
        )
        _segments.add(segment)

        currentSegmentText.clear()
        currentSegmentConflictResult = null
        currentSegmentStartTime += 10f

        return segment
    }

    override fun reset() {
        transcriptBuffer.clear()
        pendingSpeakerIds.clear()
        _segments.clear()
        currentSegmentText.clear()
        currentSegmentStartTime = 0f
        currentSegmentConflictResult = null
        currentSpeakerId = null
        lineSeq = 0
        mutedUntil = 0L
        _transcriptLines.value = emptyList()
        conflictService.reset()
    }
}
