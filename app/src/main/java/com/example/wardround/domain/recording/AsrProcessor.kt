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
import javax.inject.Inject
import javax.inject.Singleton

sealed class AsrProcessingEvent {
    data class TranscriptionUpdate(val text: String, val isFinal: Boolean) : AsrProcessingEvent()
    data class VoiceCommandDetected(val command: VoiceCommand) : AsrProcessingEvent()
    data class ConflictUpdated(val result: ConflictDetectionResult) : AsrProcessingEvent()
}

enum class VoiceCommand {
    NEXT_PATIENT, END_RECORDING
}

data class AsrSegmentData(
    val text: String,
    val beginTimeSeconds: Float,
    val endTimeSeconds: Float,
    val conflictResult: ConflictDetectionResult
)

interface AsrProcessor {
    val processingEvents: SharedFlow<AsrProcessingEvent>
    val transcriptLines: StateFlow<List<String>>
    val currentSegments: List<AsrSegmentData>

    fun processAsrResult(result: AsrResult)
    fun completeSegment(): AsrSegmentData?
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

    private val _transcriptLines = MutableStateFlow<List<String>>(emptyList())
    override val transcriptLines: StateFlow<List<String>> = _transcriptLines.asStateFlow()

    private val transcriptBuffer = mutableListOf<String>()
    private val _segments = mutableListOf<AsrSegmentData>()
    override val currentSegments: List<AsrSegmentData> get() = _segments.toList()

    private var currentSegmentStartTime = 0f
    private var currentSegmentText = StringBuilder()
    private var currentSegmentConflictResult: ConflictDetectionResult? = null

    override fun processAsrResult(result: AsrResult) {
        val text = result.text

        if (result.isFinal) {
            // 语音指令检测
            when {
                text.contains("下一位") || text.contains("下一个") || text.contains("换一个") -> {
                    _processingEvents.tryEmit(AsrProcessingEvent.VoiceCommandDetected(VoiceCommand.NEXT_PATIENT))
                    currentSegmentText.clear()
                    currentSegmentConflictResult = null
                    return
                }
                text.contains("记录结束") || text.contains("查房结束") -> {
                    _processingEvents.tryEmit(AsrProcessingEvent.VoiceCommandDetected(VoiceCommand.END_RECORDING))
                    return
                }
            }

            // 冲突检测
            val conflictResult = conflictService.detectConflict(text, 0f)
            currentSegmentConflictResult = conflictResult
            _processingEvents.tryEmit(AsrProcessingEvent.ConflictUpdated(conflictResult))

            // 累积文本
            currentSegmentText.append(text)
            transcriptBuffer.add(text)
            _transcriptLines.value = transcriptBuffer.toList()
            _processingEvents.tryEmit(AsrProcessingEvent.TranscriptionUpdate(text, true))
        } else {
            _processingEvents.tryEmit(AsrProcessingEvent.TranscriptionUpdate(text, false))
        }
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
        _segments.clear()
        currentSegmentText.clear()
        currentSegmentStartTime = 0f
        currentSegmentConflictResult = null
        _transcriptLines.value = emptyList()
        conflictService.reset()
    }
}