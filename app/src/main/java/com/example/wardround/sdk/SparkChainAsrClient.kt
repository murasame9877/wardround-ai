package com.example.wardround.sdk

import android.util.Log
import com.iflytek.sparkchain.core.asr.ASR
import com.iflytek.sparkchain.core.asr.AsrCallbacks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 基于 SparkChain SDK 的语音识别客户端
 * 替代 WebAPI 方式，使用原生 SDK 的 ASR 能力
 */
@Singleton
class SparkChainAsrClient @Inject constructor() {

    companion object {
        private const val TAG = "SparkChainAsrClient"
    }

    private var asr: ASR? = null
    private var asrListener: ((AsrResult) -> Unit)? = null
    private var isRunning = false

    private val _asrStatus = MutableStateFlow("等待连接")
    val asrStatus: StateFlow<String> = _asrStatus.asStateFlow()

    private val _asrErrorMessage = MutableStateFlow<String?>(null)
    val asrErrorMessage: StateFlow<String?> = _asrErrorMessage.asStateFlow()

    private val callbacks = object : AsrCallbacks {
        override fun onResult(result: ASR.ASRResult?, usrTag: Any?) {
            if (result == null) return
            val text = result.bestMatchText ?: ""
            val status = result.status  // 0=first, 1=intermediate, 2=final
            val isFinal = status == 2
            Log.d(TAG, "ASR result [status=$status]: $text")
            if (text.isNotBlank()) {
                asrListener?.invoke(AsrResult(text = text, isFinal = isFinal))
            }
            if (isFinal) {
                _asrStatus.value = "转写完成"
                Log.d(TAG, "session end, sid=${result.sid}")
            }
        }

        override fun onError(error: ASR.ASRError?, usrTag: Any?) {
            if (error == null) return
            Log.e(TAG, "ASR error: code=${error.code} msg=${error.errMsg} sid=${error.sid}")
            _asrStatus.value = "转写错误"
            _asrErrorMessage.value = "错误(${error.code}): ${error.errMsg}"
        }

        override fun onBeginOfSpeech() {
            Log.d(TAG, "检测到语音开始")
            _asrStatus.value = "转写中"
        }

        override fun onEndOfSpeech() {
            Log.d(TAG, "检测到语音结束")
        }
    }

    fun setAsrListener(listener: (AsrResult) -> Unit) {
        asrListener = listener
    }

    fun connect(): Boolean {
        if (isRunning) return true
        try {
            asr = ASR()
            asr?.registerCallbacks(callbacks)
            asr?.language("zh_cn")
            asr?.domain("iat")
            asr?.accent("mandarin")
            asr?.dwa("wpgs")
            asr?.vadEos(60000)  // 后端点静默检测 60s，避免说话停顿导致会话结束
            val ret = asr?.start("")
            Log.d(TAG, "ASR start result: $ret")
            if (ret == 0) {
                isRunning = true
                _asrStatus.value = "转写已连接"
                _asrErrorMessage.value = null
                return true
            } else {
                _asrStatus.value = "启动失败"
                _asrErrorMessage.value = "ASR启动失败: ret=$ret"
                return false
            }
        } catch (e: Exception) {
            Log.e(TAG, "ASR connect failed: ${e.message}", e)
            _asrStatus.value = "启动异常"
            _asrErrorMessage.value = "ASR异常: ${e.message}"
            return false
        }
    }

    fun sendAudio(audioData: ByteArray, frameStatus: Int = 1) {
        if (!isRunning) return
        try {
            asr?.write(audioData)
        } catch (e: Exception) {
            Log.e(TAG, "write audio failed: ${e.message}", e)
        }
    }

    fun sendEnd() {
        if (!isRunning) return
        try {
            asr?.stop(false)  // false = 等待最终结果
            Log.d(TAG, "ASR stop sent")
        } catch (e: Exception) {
            Log.e(TAG, "ASR stop failed: ${e.message}", e)
        }
    }

    fun disconnect() {
        sendEnd()
        try {
            isRunning = false
            asr = null
        } catch (e: Exception) {
            Log.e(TAG, "ASR disconnect failed: ${e.message}", e)
        }
    }
}