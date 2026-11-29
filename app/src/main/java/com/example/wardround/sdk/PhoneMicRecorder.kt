package com.example.wardround.sdk

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhoneMicRecorder @Inject constructor(
    private val sparkChainAsrClient: SparkChainAsrClient
) {
    companion object {
        private const val TAG = "PhoneMicRecorder"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val ASR_CHUNK_SIZE = 1280 // 40ms of 16kHz 16-bit mono
    }

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private var asrListener: ((AsrResult) -> Unit)? = null
    private var outputStream: FileOutputStream? = null
    private var isRecording = false
    private val _asrStatus = MutableStateFlow("等待连接")
    val asrStatus: StateFlow<String> = _asrStatus.asStateFlow()

    private val _asrErrorMessage = MutableStateFlow<String?>(null)
    val asrErrorMessage: StateFlow<String?> = _asrErrorMessage.asStateFlow()

    fun setAsrListener(listener: (AsrResult) -> Unit) {
        asrListener = listener
        sparkChainAsrClient.setAsrListener(listener)
    }

    fun startRecording(pcmSavePath: String): Boolean {
        if (isRecording) return false

        val bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT) * 2
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create AudioRecord: ${e.message}", e)
            _asrErrorMessage.value = "麦克风初始化失败: ${e.message}"
            return false
        }

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord not initialized")
            _asrErrorMessage.value = "麦克风未就绪"
            audioRecord?.release()
            audioRecord = null
            return false
        }

        try {
            outputStream = FileOutputStream(pcmSavePath)
        } catch (e: IOException) {
            Log.e(TAG, "Failed to create PCM file: ${e.message}", e)
            _asrErrorMessage.value = "无法创建录音文件"
            audioRecord?.release()
            audioRecord = null
            return false
        }

        // 启动 SparkChain ASR 连接
        val asrConnected = sparkChainAsrClient.connect()
        if (!asrConnected) {
            Log.w(TAG, "SparkChain ASR 连接失败，录音将保存但无实时转写")
            _asrStatus.value = sparkChainAsrClient.asrStatus.value
            _asrErrorMessage.value = sparkChainAsrClient.asrErrorMessage.value
        } else {
            _asrStatus.value = "转写已连接"
            _asrErrorMessage.value = null
        }

        audioRecord?.startRecording()
        isRecording = true

        val scope = CoroutineScope(Dispatchers.IO)
        recordingJob = scope.launch {
            val readBuffer = ByteArray(bufferSize)
            val asrBuffer = ByteArray(ASR_CHUNK_SIZE)
            var asrBufferPos = 0

            try {
                while (isActive && isRecording) {
                    val bytesRead = audioRecord?.read(readBuffer, 0, readBuffer.size) ?: -1
                    if (bytesRead > 0) {
                        // 写入 PCM 文件
                        outputStream?.write(readBuffer, 0, bytesRead)

                        // 累积到 ASR_CHUNK_SIZE 后发送给讯飞 ASR
                        var pos = 0
                        while (pos < bytesRead) {
                            val remaining = ASR_CHUNK_SIZE - asrBufferPos
                            val copySize = minOf(bytesRead - pos, remaining)
                            System.arraycopy(readBuffer, pos, asrBuffer, asrBufferPos, copySize)
                            asrBufferPos += copySize
                            pos += copySize

                            if (asrBufferPos == ASR_CHUNK_SIZE) {
                                sparkChainAsrClient.sendAudio(asrBuffer.copyOf())
                                asrBufferPos = 0
                            }
                        }
                    } else if (bytesRead < 0) {
                        Log.e(TAG, "AudioRecord read error: $bytesRead")
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "PCM read error: ${e.message}", e)
            }
        }

        return true
    }

    fun stopRecording() {
        isRecording = false

        recordingJob?.cancel()
        recordingJob = null

        try {
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping AudioRecord: ${e.message}", e)
        }

        try {
            outputStream?.close()
            outputStream = null
        } catch (e: IOException) {
            Log.e(TAG, "Error closing PCM file: ${e.message}", e)
        }

        // 断开 SparkChain ASR
        sparkChainAsrClient.disconnect()
        _asrStatus.value = "转写结束"
    }

    fun release() {
        stopRecording()
    }
}