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
    fun reset()
}

@Singleton
class ConflictServiceImpl @Inject constructor() : ConflictService {

    private val emotionAnalyzer = EmotionAnalyzer()
    private val acousticAnalyzer = AcousticEventAnalyzer(yamNet = null, panns = null)
    private val conflictDetector = ConflictDetector(acousticAnalyzer)

    override fun detectConflict(text: String, volumeScore: Float): ConflictDetectionResult {
        val textResult = TextConflictAnalyzer.analyze(text, true, System.currentTimeMillis())
        val emotionResult = emotionAnalyzer.analyze(text)

        return conflictDetector.detect(
            volumeScore = volumeScore,
            textResult = textResult,
            emotionResult = emotionResult
        )
    }

    override fun reset() {
        conflictDetector.reset()
        emotionAnalyzer.reset()
    }
}