package com.example.wardround.sdk

import android.util.Base64
import android.util.Log
import com.example.wardround.BuildConfig
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.*
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.*
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 讯飞中英识别大模型（语音听写）WebSocket 客户端
 * 基于官方 Java Demo: https://www.xfyun.cn/doc/spark/spark_zh_iat.html
 */
@Singleton
class IflytekAsrClient @Inject constructor() {

    companion object {
        private const val TAG = "IflytekAsrClient"
        private const val HOST_URL = "https://iat.xf-yun.com/v1"

        const val STATUS_FIRST_FRAME = 0
        const val STATUS_CONTINUE_FRAME = 1
        const val STATUS_LAST_FRAME = 2
    }

    private var webSocket: WebSocket? = null
    private var asrListener: ((AsrResult) -> Unit)? = null
    private var isConnected = false
    private var seq = 0
    private val gson = Gson()

    // 用于增量结果的拼接
    private val totalResultList = mutableListOf<String>()

    private val _asrStatus = MutableStateFlow("等待连接")
    val asrStatus: StateFlow<String> = _asrStatus.asStateFlow()

    private val _asrErrorMessage = MutableStateFlow<String?>(null)
    val asrErrorMessage: StateFlow<String?> = _asrErrorMessage.asStateFlow()

    fun setAsrListener(listener: (AsrResult) -> Unit) {
        asrListener = listener
    }

    fun connect(): Boolean {
        if (isConnected) return true

        val appId = BuildConfig.IFLYTEK_ASR_APP_ID
        val apiKey = BuildConfig.IFLYTEK_ASR_API_KEY
        val apiSecret = BuildConfig.IFLYTEK_ASR_API_SECRET

        if (appId.isEmpty() || apiKey.isEmpty() || apiSecret.isEmpty()) {
            Log.e(TAG, "讯飞 ASR 凭证未配置")
            _asrStatus.value = "凭证未配置"
            _asrErrorMessage.value = "讯飞ASR凭证未配置"
            return false
        }

        val authUrl = try {
            getAuthUrl(HOST_URL, apiKey, apiSecret)
        } catch (e: Exception) {
            Log.e(TAG, "构建认证 URL 失败: ${e.message}", e)
            _asrStatus.value = "认证失败"
            _asrErrorMessage.value = "认证URL构建失败: ${e.message}"
            return false
        }

        val wsUrl = authUrl.replace("http://", "ws://").replace("https://", "wss://")
        Log.d(TAG, "连接 WebSocket: $wsUrl")

        val client = OkHttpClient.Builder().build()
        val request = Request.Builder().url(wsUrl).build()

        _asrStatus.value = "连接中"
        seq = 0
        totalResultList.clear()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "WebSocket 已连接")
                isConnected = true
                _asrStatus.value = "转写已连接"
                _asrErrorMessage.value = null
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d(TAG, "收到响应: ${text.take(200)}")
                try {
                    parseResponse(text)
                } catch (e: Exception) {
                    Log.e(TAG, "解析响应失败: ${e.message}", e)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "WebSocket 失败: ${t.message}, response=$response")
                isConnected = false
                _asrStatus.value = "转写断开"
                _asrErrorMessage.value = "连接失败: ${t.message}"
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closing: $code $reason")
                webSocket.close(1000, null)
                isConnected = false
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closed: $code $reason")
                isConnected = false
                _asrStatus.value = "转写结束"
            }
        })

        return true
    }

    /**
     * 发送音频数据帧
     * @param audioData 1280 字节的 PCM 音频
     * @param frameStatus 帧状态: 0=首帧, 1=中间帧, 2=末帧
     */
    fun sendAudio(audioData: ByteArray, frameStatus: Int = STATUS_CONTINUE_FRAME) {
        if (!isConnected) return
        try {
            seq++
            val base64Audio = Base64.encodeToString(audioData, Base64.NO_WRAP)

            val json = when (frameStatus) {
                STATUS_FIRST_FRAME -> {
                    val first = buildFirstFrameJson(base64Audio)
                    Log.d(TAG, "发送首帧 [seq=$seq]: ${first.take(300)}")
                    first
                }
                STATUS_LAST_FRAME -> {
                    Log.d(TAG, "发送末帧 [seq=$seq]")
                    buildLastFrameJson()
                }
                else -> buildContinueFrameJson(base64Audio)
            }

            webSocket?.send(json)
        } catch (e: Exception) {
            Log.e(TAG, "发送音频失败: ${e.message}", e)
        }
    }

    fun sendEnd() {
        if (!isConnected) return
        seq++
        val json = buildLastFrameJson()
        webSocket?.send(json)
        Log.d(TAG, "发送结束帧")
    }

    fun disconnect() {
        sendEnd()
        try {
            webSocket?.close(1000, "用户结束")
            webSocket = null
        } catch (e: Exception) {
            Log.e(TAG, "关闭 WebSocket 失败: ${e.message}", e)
        }
        isConnected = false
    }

    // ========== 帧构建（参照官方 Demo）==========

    private fun appIdJson(): String = "\"app_id\": \"${BuildConfig.IFLYTEK_ASR_APP_ID}\""

    private fun buildFirstFrameJson(base64Audio: String): String {
        return """
{
  "header": {
    ${appIdJson()},
    "status": $STATUS_FIRST_FRAME
  },
  "parameter": {
    "iat": {
      "domain": "slm",
      "language": "zh_cn",
      "accent": "mandarin",
      "eos": 6000,
      "vinfo": 1,
      "dwa": "wpgs",
      "result": {
        "encoding": "utf8",
        "compress": "raw",
        "format": "json"
      }
    }
  },
  "payload": {
    "audio": {
      "encoding": "raw",
      "sample_rate": 16000,
      "channels": 1,
      "bit_depth": 16,
      "seq": $seq,
      "status": $STATUS_FIRST_FRAME,
      "audio": "$base64Audio"
    }
  }
}
        """.trimIndent()
    }

    private fun buildContinueFrameJson(base64Audio: String): String {
        return """
{
  "header": {
    ${appIdJson()},
    "status": $STATUS_CONTINUE_FRAME
  },
  "payload": {
    "audio": {
      "encoding": "raw",
      "sample_rate": 16000,
      "channels": 1,
      "bit_depth": 16,
      "seq": $seq,
      "status": $STATUS_CONTINUE_FRAME,
      "audio": "$base64Audio"
    }
  }
}
        """.trimIndent()
    }

    private fun buildLastFrameJson(): String {
        return """
{
  "header": {
    ${appIdJson()},
    "status": $STATUS_LAST_FRAME
  },
  "payload": {
    "audio": {
      "encoding": "raw",
      "sample_rate": 16000,
      "channels": 1,
      "bit_depth": 16,
      "seq": $seq,
      "status": $STATUS_LAST_FRAME,
      "audio": ""
    }
  }
}
        """.trimIndent()
    }

    // ========== 响应解析（参照官方 Demo）==========

    private fun parseResponse(jsonText: String) {
        val response = try {
            gson.fromJson(jsonText, IatResponse::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "JSON 解析失败: ${e.message}")
            return
        }

        if (response == null) return

        // 检查错误码
        if (response.header.code != 0) {
            Log.e(TAG, "ASR 错误: code=${response.header.code} message=${response.header.message} sid=${response.header.sid}")
            _asrStatus.value = "转写错误"
            _asrErrorMessage.value = "错误(${response.header.code}): ${response.header.message}"
            // 打印完整响应帮助排查
            Log.e(TAG, "完整错误响应: $jsonText")
            return
        }

        val payload = response.payload ?: return
        val result = payload.result ?: return

        // 解析 base64 编码的识别结果
        val text = result.text ?: return
        if (text.isEmpty()) return

        val decodedBytes = try {
            Base64.decode(text, Base64.DEFAULT)
        } catch (e: Exception) {
            Log.e(TAG, "Base64 解码失败: ${e.message}")
            return
        }
        val decodedText = String(decodedBytes, StandardCharsets.UTF_8)
        Log.d(TAG, "解码结果: $decodedText")

        val textResult = try {
            gson.fromJson(decodedText, IatTextResult::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "结果 JSON 解析失败: ${e.message}, text=$decodedText")
            return
        }

        if (textResult == null || textResult.ws == null) return

        // 拼接当前词
        val sb = StringBuilder()
        for (ws in textResult.ws) {
            for (cw in ws.cw) {
                sb.append(cw.w)
            }
        }
        val currentText = sb.toString()

        // 按 pgs 处理增量结果
        when (textResult.pgs) {
            "apd" -> {
                // 追加
                totalResultList.add(currentText)
            }
            "rpl" -> {
                // 替换: rg[0] 到 rg[1] 的索引范围
                val rg = textResult.rg ?: emptyList()
                if (rg.size >= 2) {
                    val from = rg[0]
                    val to = rg[1]
                    while (totalResultList.size <= to) totalResultList.add("")
                    totalResultList[to] = currentText
                    // 清除替换范围内的旧结果
                    for (i in from until to) {
                        if (i < totalResultList.size) totalResultList[i] = ""
                    }
                }
            }
        }

        val fullText = totalResultList.joinToString("")
        val isFinal = result.status == STATUS_LAST_FRAME

        Log.d(TAG, "ASR ${if (isFinal) "FINAL" else "PARTIAL"} [pgs=${textResult.pgs}]: $fullText")

        if (fullText.isNotBlank()) {
            asrListener?.invoke(AsrResult(text = fullText, isFinal = isFinal))
        }

        // 最终结果返回完毕
        if (isFinal) {
            Log.d(TAG, "session end, sid=${response.header.sid}")
            _asrStatus.value = "转写完成"
        }
    }

    // ========== 鉴权 URL 构建 ==========

    private fun getAuthUrl(hostUrl: String, apiKey: String, apiSecret: String): String {
        val url = URL(hostUrl)
        val format = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US)
        format.timeZone = TimeZone.getTimeZone("GMT")
        val date = format.format(Date())

        val signatureOrigin = "host: ${url.host}\ndate: $date\nGET ${url.path} HTTP/1.1"
        val mac = Mac.getInstance("hmacsha256")
        val spec = SecretKeySpec(apiSecret.toByteArray(StandardCharsets.UTF_8), "hmacsha256")
        mac.init(spec)
        val hexDigits = mac.doFinal(signatureOrigin.toByteArray(StandardCharsets.UTF_8))
        val sha = Base64.encodeToString(hexDigits, Base64.NO_WRAP)

        val authorization = "api_key=\"$apiKey\", algorithm=\"hmac-sha256\", headers=\"host date request-line\", signature=\"$sha\""
        val authBase64 = Base64.encodeToString(authorization.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)

        val encodedAuth = URLEncoder.encode(authBase64, "UTF-8")
        val encodedDate = URLEncoder.encode(date, "UTF-8").replace("+", "%20")
        val encodedHost = URLEncoder.encode(url.host, "UTF-8")
        val result = "https://${url.host}${url.path}?authorization=$encodedAuth&date=$encodedDate&host=$encodedHost"
        Log.d(TAG, "鉴权 URL: $result")
        return result
    }

    // ========== 响应数据类 ==========

    data class IatResponse(
        val header: IatHeader,
        val payload: IatPayload?
    )

    data class IatHeader(
        val code: Int = 0,
        val message: String = "",
        val sid: String = "",
        val status: Int = 0
    )

    data class IatPayload(
        val result: IatResult?
    )

    data class IatResult(
        val text: String? = null,
        val status: Int = 0
    )

    data class IatTextResult(
        val ws: List<WsItem>? = null,
        val pgs: String = "",
        val rg: List<Int>? = null
    )

    data class WsItem(
        val cw: List<CwItem> = emptyList()
    )

    data class CwItem(
        val w: String = ""
    )
}