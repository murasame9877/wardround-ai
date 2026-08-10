package com.example.wardround.util

import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * PCM 原始音频转 WAV 格式工具
 * 为 PCM 数据添加 44 字节 WAV 文件头，使其可被 MediaPlayer 播放
 */
object PcmToWavConverter {

    private const val TAG = "PcmToWavConverter"
    private const val SAMPLE_RATE = 16000
    private const val CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16

    /**
     * 将 PCM 文件转换为 WAV 文件
     * @param pcmFilePath PCM 文件路径
     * @return WAV 文件路径，转换失败返回 null
     */
    fun convert(pcmFilePath: String): String? {
        val pcmFile = File(pcmFilePath)
        if (!pcmFile.exists()) {
            Log.w(TAG, "PCM file not found: $pcmFilePath")
            return null
        }

        val wavFilePath = pcmFilePath.replace(".pcm", ".wav")
        val wavFile = File(wavFilePath)

        return try {
            val pcmData = pcmFile.readBytes()
            if (pcmData.isEmpty()) {
                Log.w(TAG, "PCM data is empty")
                return null
            }

            FileOutputStream(wavFile).use { fos ->
                val dataSize = pcmData.size
                val fileSize = 36 + dataSize
                val byteRate = SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8
                val blockAlign = CHANNELS * BITS_PER_SAMPLE / 8

                // RIFF header
                fos.write("RIFF".toByteArray())
                fos.write(intToBytes(fileSize))
                fos.write("WAVE".toByteArray())

                // fmt chunk
                fos.write("fmt ".toByteArray())
                fos.write(intToBytes(16))          // chunk size
                fos.write(shortToBytes(1))          // PCM format
                fos.write(shortToBytes(CHANNELS))
                fos.write(intToBytes(SAMPLE_RATE))
                fos.write(intToBytes(byteRate))
                fos.write(shortToBytes(blockAlign))
                fos.write(shortToBytes(BITS_PER_SAMPLE))

                // data chunk
                fos.write("data".toByteArray())
                fos.write(intToBytes(dataSize))
                fos.write(pcmData)
            }

            Log.d(TAG, "WAV converted: $wavFilePath (${wavFile.length()} bytes)")
            wavFilePath
        } catch (e: Exception) {
            Log.e(TAG, "PCM to WAV conversion failed: ${e.message}")
            null
        }
    }

    private fun intToBytes(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        (value shr 8 and 0xFF).toByte(),
        (value shr 16 and 0xFF).toByte(),
        (value shr 24 and 0xFF).toByte()
    )

    private fun shortToBytes(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        (value shr 8 and 0xFF).toByte()
    )
}