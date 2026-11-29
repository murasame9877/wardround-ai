package com.example.wardround.domain.analyzer

import android.util.Log
import com.example.wardround.domain.audio.Emotion2VecClassifier

/**
 * 情绪层：双模情感识别
 * - 优先使用 emotion2vec ONNX 模型进行语音情绪识别
 * - 回退到基于文本关键词的匹配
 */
class EmotionAnalyzer(
    private val emotion2Vec: Emotion2VecClassifier? = null
) {
    companion object {
        private const val TAG = "EmotionAnalyzer"
    }

    enum class Emotion(val label: String) {
        ANGRY("ANGRY"),
        FEARFUL("FEARFUL"),
        SAD("SAD"),
        DISGUSTED("DISGUSTED"),
        HAPPY("HAPPY"),
        SURPRISED("SURPRISED"),
        NEUTRAL("NEUTRAL")
    }

    data class EmotionResult(
        val emotion: Emotion,
        val confidence: Float,
        val score: Float  // 冲突相关度 0-1
    )

    // 最新一次音频情绪推理结果（来自 emotion2vec）
    @Volatile
    private var latestAudioResult: EmotionResult? = null

    val isAudioEmotionAvailable: Boolean
        get() = emotion2Vec?.isLoaded == true

    /**
     * 对音频样本进行实时情绪识别（emotion2vec ONNX）
     * @param audioSamples 16kHz 单声道 PCM 浮点样本 [-1.0, 1.0]
     * @return 情绪识别结果，若模型不可用则返回 null
     */
    fun processAudio(audioSamples: FloatArray): EmotionResult? {
        if (emotion2Vec == null || !emotion2Vec.isLoaded) return null

        val result = emotion2Vec.predict(audioSamples) ?: return null

        // 映射 emotion2vec 标签到 Emotion 枚举
        val emotion = mapLabelToEmotion(result.label)
        val score = result.conflictScore

        val emotionResult = EmotionResult(emotion, result.confidence, score)
        latestAudioResult = emotionResult

        Log.d(TAG, "Audio emotion: ${emotion.label} conf=${result.confidence} score=$score")
        return emotionResult
    }

    /**
     * 获取最新的音频情绪结果（用于文本段冲突检测时融合）
     */
    fun getLatestAudioResult(): EmotionResult? = latestAudioResult

    /**
     * 基于文本关键词的情绪推断（回退方案）
     * 当 emotion2vec 不可用时使用此方法
     */
    fun analyze(text: String): EmotionResult {
        // 优先使用音频情绪结果
        val audioResult = latestAudioResult
        if (audioResult != null && audioResult.confidence > 0.3f) {
            // 有可信的音频情绪结果，直接使用
            val result = audioResult
            latestAudioResult = null  // 消费后清空，避免重复使用
            return result
        }

        // 回退到文本关键词匹配
        return analyzeText(text)
    }

    /**
     * 纯文本关键词情绪分析（始终可用）
     */
    fun analyzeText(text: String): EmotionResult {
        val angryWords = listOf(
            "气死", "烦死", "滚", "混蛋", "去死", "打死",
            "火大", "忍无可忍", "闭嘴", "放屁", "胡说",
            "扯淡", "滚蛋", "欠揍", "找打", "别惹我"
        )
        val fearfulWords = listOf(
            "害怕", "担心", "不敢", "吓", "恐怖",
            "吓人", "可怕", "恐惧", "心惊", "胆战"
        )
        val sadWords = listOf(
            "难过", "伤心", "绝望", "哭", "泪",
            "无助", "委屈", "冤枉", "没办法", "没救了"
        )
        val disgustedWords = listOf(
            "恶心", "讨厌", "烦人", "晦气", "脏",
            "受不了", "太差", "垃圾", "坑人", "黑心"
        )

        val angryScore = angryWords.count { text.contains(it) }.toFloat() / angryWords.size
        val fearfulScore = fearfulWords.count { text.contains(it) }.toFloat() / fearfulWords.size
        val sadScore = sadWords.count { text.contains(it) }.toFloat() / sadWords.size
        val disgustedScore = disgustedWords.count { text.contains(it) }.toFloat() / disgustedWords.size

        // 冲突相关度：ANGRY > DISGUSTED > FEARFUL > SAD
        return when {
            angryScore > 0f -> EmotionResult(
                Emotion.ANGRY,
                angryScore.coerceAtMost(1f),
                angryScore
            )
            disgustedScore > 0f -> EmotionResult(
                Emotion.DISGUSTED,
                disgustedScore.coerceAtMost(1f),
                disgustedScore * 0.9f
            )
            fearfulScore > 0f -> EmotionResult(
                Emotion.FEARFUL,
                fearfulScore.coerceAtMost(1f),
                fearfulScore * 0.8f
            )
            sadScore > 0f -> EmotionResult(
                Emotion.SAD,
                sadScore.coerceAtMost(1f),
                sadScore * 0.6f
            )
            else -> EmotionResult(Emotion.NEUTRAL, 0f, 0f)
        }
    }

    /**
     * 接收 SDK speaker-id 能力返回的语音情绪事件。
     * 比文本情绪可靠，优先用于下一句冲突检测。
     */
    fun setExternalEmotion(label: String, confidence: Float = 0.8f) {
        val emotion = mapLabelToEmotion(label)
        val score = when (emotion) {
            Emotion.ANGRY -> 0.9f
            Emotion.DISGUSTED -> 0.75f
            Emotion.FEARFUL -> 0.7f
            Emotion.SAD -> 0.5f
            Emotion.SURPRISED -> 0.2f
            else -> 0f
        }
        latestAudioResult = EmotionResult(emotion, confidence, score)
    }

    /**
     * 将 emotion2vec 标签映射到 Emotion 枚举
     */
    private fun mapLabelToEmotion(label: String): Emotion {
        return when (label.lowercase()) {
            "angry" -> Emotion.ANGRY
            "disgusted" -> Emotion.DISGUSTED
            "fearful" -> Emotion.FEARFUL
            "sad" -> Emotion.SAD
            "happy" -> Emotion.HAPPY
            "surprised" -> Emotion.SURPRISED
            else -> Emotion.NEUTRAL
        }
    }

    /**
     * 重置音频情绪状态（新录音段开始时调用）
     */
    fun reset() {
        latestAudioResult = null
    }
}