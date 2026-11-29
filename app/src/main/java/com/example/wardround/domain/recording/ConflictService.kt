package com.example.wardround.domain.recording

import com.example.wardround.domain.analyzer.AcousticEventAnalyzer
import com.example.wardround.domain.analyzer.ConflictDetectionResult
import com.example.wardround.domain.analyzer.ConflictDetector
import com.example.wardround.domain.analyzer.EmotionAnalyzer
import com.example.wardround.domain.analyzer.TextConflictAnalyzer
import javax.inject.Inject
import javax.inject.Singleton

interface ConflictService {
    fun detectConflict(text: String, volumeScore: Float): ConflictDetectionResult
    fun updateVoiceEmotion(emotion: String)
    fun updateProsody(speechRate: Double?, volume: Double?)
    fun reset()
}

@Singleton
class ConflictServiceImpl @Inject constructor() : ConflictService {

    private val emotionAnalyzer = EmotionAnalyzer()
    private val acousticAnalyzer = AcousticEventAnalyzer(yamNet = null, panns = null)
    private val conflictDetector = ConflictDetector(acousticAnalyzer)
    private var latestVolumeScore = 0f

    override fun detectConflict(text: String, volumeScore: Float): ConflictDetectionResult {
        val textResult = TextConflictAnalyzer.analyze(text, true, System.currentTimeMillis())
        val emotionResult = emotionAnalyzer.analyze(text)
        val effectiveVolume = maxOf(volumeScore, latestVolumeScore)
        latestVolumeScore = 0f

        return conflictDetector.detect(
            volumeScore = effectiveVolume,
            textResult = textResult,
            emotionResult = emotionResult
        )
    }

    override fun updateVoiceEmotion(emotion: String) {
        emotionAnalyzer.setExternalEmotion(emotion)
    }

    override fun updateProsody(speechRate: Double?, volume: Double?) {
        val volumeScore = volume?.let {
            when {
                it >= 0.0 -> 0f
                it >= -15.0 -> 1f
                it >= -25.0 -> 0.7f
                it >= -35.0 -> 0.4f
                it >= -45.0 -> 0.2f
                else -> 0f
            }
        } ?: 0f
        val rateScore = speechRate?.let {
            when {
                it >= 7.0 -> 0.8f
                it >= 5.5 -> 0.5f
                else -> 0f
            }
        } ?: 0f
        latestVolumeScore = maxOf(latestVolumeScore, volumeScore, rateScore)
    }

    override fun reset() {
        conflictDetector.reset()
        emotionAnalyzer.reset()
        latestVolumeScore = 0f
    }
}