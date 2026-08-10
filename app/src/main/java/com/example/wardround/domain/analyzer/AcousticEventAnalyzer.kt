package com.example.wardround.domain.analyzer

import android.util.Log
import com.example.wardround.domain.audio.AudioBufferProcessor
import com.example.wardround.domain.audio.PannsClassifier
import com.example.wardround.domain.audio.YamNetClassifier
import com.example.wardround.domain.audio.YamNetResult

/**
 * 声学事件层：基于 YAMNet / PANNs CNN6 TFLite 的实时音频事件检测
 *
 * 接收 PCM 数据流，通过 YAMNet 或 PANNs 识别喊叫、争吵、哭泣等冲突相关声学事件。
 * 若模型未加载，回退到基于 RMS 的简单检测。
 *
 * 优先级: PANNs CNN6 > YAMNet > RMS fallback
 */
class AcousticEventAnalyzer(
    private val yamNet: YamNetClassifier?,
    private val panns: PannsClassifier? = null,
    var usePannsIfAvailable: Boolean = true
) {

    companion object {
        private const val TAG = "AcousticEventAnalyzer"

        // YAMNet 类别 -> 本地事件映射
        private val SHOUT_CLASSES = setOf(6, 9)      // Shout, Yell
        private val SCREAM_CLASSES = setOf(11)         // Screaming
        private val CRY_CLASSES = setOf(19)            // Crying
        private val ANGER_CLASSES = setOf(25, 432, 433) // Angry, Argument, Aggressive

        // PANNs 标签 -> 本地事件映射 (AudioSet 527类)
        private val SHOUT_LABELS = setOf("Shout", "Yell", "Shout (wail)")
        private val SCREAM_LABELS = setOf("Screaming")
        private val CRY_LABELS = setOf("Crying, sobbing", "Wail, moan")
        private val ANGER_LABELS = setOf("Angry speech", "Argument", "Dispute", "Battle cry", "Fight")

        // 冲突得分阈值
        private const val SHOUT_THRESHOLD = 0.3f
        private const val SCREAM_THRESHOLD = 0.2f
        private const val ANGER_THRESHOLD = 0.3f
    }

    enum class AcousticEvent(val label: String, val id: Int) {
        SHOUT("Shout", 6),
        YELL("Yell", 9),
        SCREAMING("Screaming", 11),
        CRYING("Crying", 19),
        ANGRY("Angry", 25),
        ARGUMENT("Argument", 432)
    }

    data class EventResult(
        val event: AcousticEvent?,
        val confidence: Float,
        val score: Float  // 冲突相关度 0-1
    )

    private val bufferProcessor = AudioBufferProcessor()

    // 运行期最高冲突分数
    private var peakScore = 0f
    private var peakEvent: AcousticEvent? = null

    /**
     * 当前使用的模型类型
     */
    private fun resolvedModel(): String = when {
        usePannsIfAvailable && panns != null && panns.isLoaded -> "PANNs"
        yamNet != null && yamNet.isLoaded -> "YAMNet"
        else -> "Fallback"
    }

    /**
     * 处理 PCM 数据块，返回当前窗口的声学事件检测结果
     */
    fun process(chunk: ShortArray): EventResult {
        // 优先使用 PANNs
        if (usePannsIfAvailable && panns != null && panns.isLoaded) {
            return processWithPanns(chunk)
        }

        if (yamNet != null && yamNet.isLoaded) {
            return processWithYamNet(chunk)
        }

        return fallbackAnalyze(chunk)
    }

    /**
     * 使用 PANNs CNN6 处理
     */
    private fun processWithPanns(chunk: ShortArray): EventResult {
        val windows = bufferProcessor.append(chunk)
        if (windows.isEmpty()) {
            return EventResult(null, 0f, peakScore)
        }

        var bestResult = EventResult(null, 0f, 0f)
        for (window in windows) {
            val result = panns?.classify(window) ?: continue
            val event = mapPannsToEvent(result)

            if (event.score > bestResult.score) {
                bestResult = event
            }
        }

        if (bestResult.score > peakScore) {
            peakScore = bestResult.score
            peakEvent = bestResult.event
        }

        return bestResult
    }

    /**
     * 使用 YAMNet 处理
     */
    private fun processWithYamNet(chunk: ShortArray): EventResult {
        val windows = bufferProcessor.append(chunk)
        if (windows.isEmpty()) {
            return EventResult(null, 0f, peakScore)
        }

        var bestResult = EventResult(null, 0f, 0f)
        for (window in windows) {
            val result = yamNet?.classify(window) ?: continue
            val event = mapYamNetToEvent(result)

            if (event.score > bestResult.score) {
                bestResult = event
            }
        }

        if (bestResult.score > peakScore) {
            peakScore = bestResult.score
            peakEvent = bestResult.event
        }

        return bestResult
    }

    /**
     * 获取当前段内的峰值冲突分数（用于最终评分）
     */
    fun getPeakScore(): Float = peakScore

    fun getPeakEvent(): AcousticEvent? = peakEvent

    /**
     * 重置状态（新录音段开始时调用）
     */
    fun reset() {
        bufferProcessor.reset()
        peakScore = 0f
        peakEvent = null
    }

    /**
     * 将 PANNs 输出映射到本地声学事件
     */
    private fun mapPannsToEvent(result: PannsClassifier.PannsResult): EventResult {
        val scores = result.conflictScores

        var maxScore = 0f
        var detectedEvent: AcousticEvent? = null

        // Screaming（最严重的冲突信号）
        val screamScore = SCREAM_LABELS.maxOfOrNull { scores[it] ?: 0f } ?: 0f
        if (screamScore > SCREAM_THRESHOLD && screamScore > maxScore) {
            maxScore = screamScore
            detectedEvent = AcousticEvent.SCREAMING
        }

        // Shout/Yell
        val shoutScore = SHOUT_LABELS.maxOfOrNull { scores[it] ?: 0f } ?: 0f
        if (shoutScore > SHOUT_THRESHOLD && shoutScore > maxScore) {
            maxScore = shoutScore
            detectedEvent = AcousticEvent.SHOUT
        }

        // Angry/Argument
        val angerScore = ANGER_LABELS.maxOfOrNull { scores[it] ?: 0f } ?: 0f
        if (angerScore > ANGER_THRESHOLD && angerScore > maxScore) {
            maxScore = angerScore
            detectedEvent = AcousticEvent.ANGRY
        }

        // Crying
        val cryScore = CRY_LABELS.maxOfOrNull { scores[it] ?: 0f } ?: 0f
        if (cryScore > 0.3f && cryScore > maxScore) {
            maxScore = cryScore
            detectedEvent = AcousticEvent.CRYING
        }

        val confidence = maxScore.coerceIn(0f, 1f)
        return EventResult(detectedEvent, confidence, confidence)
    }

    /**
     * 将 YAMNet 输出映射到本地声学事件
     */
    private fun mapYamNetToEvent(result: YamNetResult): EventResult {
        val scores = result.conflictScores

        // 检查各类冲突事件
        var maxScore = 0f
        var detectedEvent: AcousticEvent? = null

        // Screaming（最严重的冲突信号）
        val screamScore = SCREAM_CLASSES.maxOfOrNull { scores[it] ?: 0f } ?: 0f
        if (screamScore > SCREAM_THRESHOLD && screamScore > maxScore) {
            maxScore = screamScore
            detectedEvent = AcousticEvent.SCREAMING
        }

        // Shout/Yell
        val shoutScore = SHOUT_CLASSES.maxOfOrNull { scores[it] ?: 0f } ?: 0f
        if (shoutScore > SHOUT_THRESHOLD && shoutScore > maxScore) {
            maxScore = shoutScore
            detectedEvent = AcousticEvent.SHOUT
        }

        // Angry/Argument
        val angerScore = ANGER_CLASSES.maxOfOrNull { scores[it] ?: 0f } ?: 0f
        if (angerScore > ANGER_THRESHOLD && angerScore > maxScore) {
            maxScore = angerScore
            detectedEvent = AcousticEvent.ANGRY
        }

        // Crying
        val cryScore = scores[19] ?: 0f
        if (cryScore > 0.3f && cryScore > maxScore) {
            maxScore = cryScore
            detectedEvent = AcousticEvent.CRYING
        }

        val confidence = maxScore.coerceIn(0f, 1f)
        return EventResult(detectedEvent, confidence, confidence)
    }

    /**
     * 回退方案：基于 RMS 的简单检测（模型未加载时使用）
     */
    private fun fallbackAnalyze(chunk: ShortArray): EventResult {
        // 计算 RMS
        var sumSq = 0.0
        for (s in chunk) {
            sumSq += (s.toDouble() * s.toDouble())
        }
        val rms = Math.sqrt(sumSq / chunk.size) / 32768.0
        val volumeScore = rms.coerceIn(0.0, 1.0).toFloat()

        return if (volumeScore > 0.7f) {
            EventResult(AcousticEvent.SHOUT, volumeScore, volumeScore)
        } else if (volumeScore > 0.5f) {
            EventResult(AcousticEvent.YELL, volumeScore * 0.8f, volumeScore * 0.8f)
        } else {
            EventResult(null, 0f, 0f)
        }
    }
}