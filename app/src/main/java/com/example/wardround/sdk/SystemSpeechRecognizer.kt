package com.example.wardround.sdk

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 基于 Android 内置 SpeechRecognizer 的语音识别客户端
 * 支持长时间连续识别、多段对话，无时长限制
 */
@Singleton
class SystemSpeechRecognizer @Inject constructor(
    private val context: Context
) {
    companion object {
        private const val TAG = "SystemSpeechRec"
        private const val RESTART_DELAY_MS = 300L
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var asrListener: ((AsrResult) -> Unit)? = null
    private var isRunning = false
    private var isDestroyed = false

    private val _asrStatus = MutableStateFlow("等待连接")
    val asrStatus: StateFlow<String> = _asrStatus.asStateFlow()

    private val _asrErrorMessage = MutableStateFlow<String?>(null)
    val asrErrorMessage: StateFlow<String?> = _asrErrorMessage.asStateFlow()

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "onReadyForSpeech")
            _asrStatus.value = "正在听..."
            _asrErrorMessage.value = null
        }

        override fun onBeginningOfSpeech() {
            Log.d(TAG, "onBeginningOfSpeech - 检测到语音")
            _asrStatus.value = "转写中"
        }

        override fun onRmsChanged(rmsdB: Float) {
            // 音量变化，可用于波形显示
        }

        override fun onBufferReceived(buffer: ByteArray?) {
            // 原始音频数据
        }

        override fun onEndOfSpeech() {
            Log.d(TAG, "onEndOfSpeech - 语音结束")
            _asrStatus.value = "识别中..."
        }

        override fun onError(error: Int) {
            val errorMsg = getErrorText(error)
            Log.e(TAG, "onError: $error - $errorMsg")
            _asrStatus.value = "识别错误"
            _asrErrorMessage.value = errorMsg

            // 非致命错误时自动重启
            if (isRunning && error != SpeechRecognizer.ERROR_CLIENT) {
                android.os.Handler(context.mainLooper).postDelayed({
                    if (isRunning && !isDestroyed) {
                        startListeningInternal()
                    }
                }, RESTART_DELAY_MS)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val results = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = results?.firstOrNull() ?: return
            Log.d(TAG, "onPartialResults: $text")
            asrListener?.invoke(AsrResult(text = text, isFinal = false))
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: return
            Log.d(TAG, "onResults (final): $text")
            asrListener?.invoke(AsrResult(text = text, isFinal = true))

            // 连续识别：自动重启监听
            if (isRunning && !isDestroyed) {
                android.os.Handler(context.mainLooper).postDelayed({
                    if (isRunning && !isDestroyed) {
                        startListeningInternal()
                    }
                }, RESTART_DELAY_MS)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {
            Log.d(TAG, "onEvent: $eventType")
        }
    }

    fun setAsrListener(listener: (AsrResult) -> Unit) {
        asrListener = listener
    }

    fun connect(): Boolean {
        if (isRunning) return true
        if (isDestroyed) {
            Log.w(TAG, "Already destroyed, cannot reconnect")
            return false
        }

        return try {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _asrStatus.value = "不可用"
                _asrErrorMessage.value = "设备不支持语音识别"
                Log.e(TAG, "SpeechRecognizer is not available")
                return false
            }

            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(recognitionListener)

            val success = startListeningInternal()
            if (success) {
                isRunning = true
                _asrStatus.value = "已连接"
                _asrErrorMessage.value = null
            }
            success
        } catch (e: Exception) {
            Log.e(TAG, "connect failed: ${e.message}", e)
            _asrStatus.value = "启动异常"
            _asrErrorMessage.value = "系统语音识别异常: ${e.message}"
            false
        }
    }

    private fun startListeningInternal(): Boolean {
        return try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "zh-CN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 500)
            }
            speechRecognizer?.startListening(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "startListening failed: ${e.message}", e)
            false
        }
    }

    fun disconnect() {
        isRunning = false
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.e(TAG, "stopListening failed: ${e.message}", e)
        }
        _asrStatus.value = "识别结束"
    }

    fun destroy() {
        disconnect()
        isDestroyed = true
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e(TAG, "destroy failed: ${e.message}", e)
        }
        speechRecognizer = null
        asrListener = null
    }

    private fun getErrorText(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "音频错误"
        SpeechRecognizer.ERROR_CLIENT -> "客户端错误"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "缺少录音权限"
        SpeechRecognizer.ERROR_NETWORK -> "网络错误"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "网络超时"
        SpeechRecognizer.ERROR_NO_MATCH -> "未识别到语音"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "识别服务繁忙"
        SpeechRecognizer.ERROR_SERVER -> "服务器错误"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "语音超时（未检测到说话）"
        else -> "未知错误 ($error)"
    }
}