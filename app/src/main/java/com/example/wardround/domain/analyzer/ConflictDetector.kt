package com.example.wardround.domain.analyzer

import android.util.Log
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.domain.analyzer.EmotionAnalyzer.Emotion
import kotlin.math.roundToInt

/**
 * 冲突检测结果
 */
data class ConflictDetectionResult(
    val tensionScore: Int,           // 0-100
    val tensionLevel: TensionLevel,
    val volumeScore: Float,          // 音量层
    val keywordScore: Float,         // 文本层关键词
    val keywordsHit: List<String>,
    val speedScore: Float,           // 语速
    val interruptionScore: Float,    // 打断
    val emotionLabel: String,        // 情感标签
    val emotionConfidence: Float,
    val acousticEvent: String,       // 声学事件
    val acousticConfidence: Float
)

/**
 * 四层融合冲突检测器
 * 综合音量 + 文本 + 情绪 + 声学事件 四层信号
 *
 * 融合权重：
 *   音量层 × 0.30
 * + 文本层 × 0.25
 * + 情绪层 × 0.25
 * + 事件层 × 0.20 (YAMNet TFLite)
 */
class ConflictDetector(
    private val acousticAnalyzer: AcousticEventAnalyzer
) {

    companion object {
        private const val TAG = "ConflictDetector"

        // 可调节阈值（降低以便测试，后续可根据实际数据调高）
        var normalThreshold = 10
        var attentionThreshold = 22
        var suspectedThreshold = 40
    }

    /**
     * 喂入实时 PCM 数据到声学分析层（YAMNet）
     */
    fun feedPcm(chunk: ShortArray) {
        acousticAnalyzer.process(chunk)
    }

    /**
     * 执行四层融合检测
     * 声学层使用运行期累积的峰值分数
     */
    fun detect(
        volumeScore: Float,
        textResult: TextConflictAnalyzer.TextAnalysisResult,
        emotionResult: EmotionAnalyzer.EmotionResult
    ): ConflictDetectionResult {
        // 声学层：使用 YAMNet 峰值分数
        val acousticScore = acousticAnalyzer.getPeakScore()
        val acousticEvent = acousticAnalyzer.getPeakEvent()
        val acousticConfidence = acousticScore

        // 加权融合
        val weightedScore = (
            volumeScore * 0.30f +
            textResult.score * 0.25f +
            emotionResult.score * 0.25f +
            acousticScore * 0.20f
        ) * 100f

        val score = weightedScore.roundToInt().coerceIn(0, 100)

        val level = when {
            score <= normalThreshold -> TensionLevel.NORMAL
            score <= attentionThreshold -> TensionLevel.ATTENTION
            score <= suspectedThreshold -> TensionLevel.SUSPECTED
            else -> TensionLevel.SEVERE
        }

        Log.d(TAG, "detect: score=$score level=$level vol=$volumeScore text=${textResult.score} emo=${emotionResult.score} acoustic=$acousticScore event=${acousticEvent?.label ?: "none"}")

        return ConflictDetectionResult(
            tensionScore = score,
            tensionLevel = level,
            volumeScore = volumeScore,
            keywordScore = textResult.score,
            keywordsHit = textResult.keywordsHit,
            speedScore = textResult.speedScore,
            interruptionScore = textResult.interruptionScore,
            emotionLabel = emotionResult.emotion.label,
            emotionConfidence = emotionResult.confidence,
            acousticEvent = acousticEvent?.label ?: "",
            acousticConfidence = acousticConfidence
        )
    }

    fun reset() {
        VolumeAnalyzer.reset()
        TextConflictAnalyzer.reset()
        acousticAnalyzer.reset()
    }
}