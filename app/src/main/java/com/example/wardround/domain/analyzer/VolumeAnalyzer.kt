package com.example.wardround.domain.analyzer

import kotlin.math.sqrt

/**
 * 音量层：RMS 滑动窗口突增检测
 * 纯计算，无模型
 */
object VolumeAnalyzer {

    private const val WINDOW_SIZE = 1600  // 100ms @ 16kHz
    private var baselineRms = 0.0
    private var baselineSet = false

    fun analyze(pcmData: ByteArray): Float {
        if (pcmData.size < 2) return 0f

        // 计算RMS
        val samples = pcmData.size / 2
        var sumSq = 0.0
        for (i in 0 until samples) {
            val lo = pcmData[i * 2].toInt() and 0xFF
            val hi = pcmData[i * 2 + 1].toInt()
            val sample = (hi shl 8) or lo
            sumSq += (sample * sample).toDouble()
        }
        val rms = sqrt(sumSq / samples)

        // 基线校准
        if (!baselineSet) {
            baselineRms = rms
            baselineSet = true
            return 0f
        }

        // 计算突增程度
        if (baselineRms < 1.0) return 0f
        val ratio = (rms / baselineRms).toFloat()

        // 缓慢更新基线
        baselineRms = baselineRms * 0.95 + rms * 0.05

        // 映射到 0-1
        return when {
            ratio < 1.5f -> 0f
            ratio < 2.0f -> (ratio - 1.5f) / 0.5f * 0.5f
            ratio < 3.0f -> 0.5f + (ratio - 2.0f) * 0.5f
            else -> 1f
        }
    }

    fun reset() {
        baselineRms = 0.0
        baselineSet = false
    }
}