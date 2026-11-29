package com.example.wardround.sdk

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.wardround.BuildConfig
import com.vision.headset.open.VHOError
import com.vision.headset.open.VHOManager
import com.vision.headset.open.VHOManagerConfig
import com.vision.headset.open.VHOEmotionDetectedEvent
import com.vision.headset.open.VHOProsodyDetectedEvent
import com.vision.headset.open.VHORecordListener
import com.vision.headset.open.VHORecordType
import com.vision.headset.open.VHOSpeakerEvent
import com.vision.headset.open.VHOTextStreamAbility
import com.vision.headset.open.VHOTextStreamResult
import com.vision.headset.open.VHOTextStreamResultType
import com.vision.headset.open.auth.VHOCredentials
import com.vision.headset.open.auth.VHODeviceVerifyPolicy
import com.vision.headset.sdk.OnConnectChangeListener
import com.vision.headset.sdk.OnResultListener
import com.vision.headset.sdk.entity.PowerEntity
import com.vision.headset.sdk.entity.SNEntity
import com.vision.headset.sdk.enums.GaiaConnectStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class HeadsetState(
    val isBluetoothEnabled: Boolean = false,
    val isSppConnected: Boolean = false,
    val isAppVerified: Boolean = false,
    val isDeviceVerified: Boolean = false,
    val isRecording: Boolean = false,
    val leftPower: Int = -1,
    val rightPower: Int = -1,
    val deviceName: String = "",
    val deviceMac: String = "",
    val deviceSn: String = "",
    val enabledServices: String = "",
    val hasTextStream: Boolean = false,
    val authError: String? = null,
    val lastConnectError: String = "",
    val statusText: String = "未连接"
)

data class AsrResult(
    val text: String,
    val isFinal: Boolean,
    val beginTime: Float = 0f,
    val endTime: Float = 0f,
    val sentenceId: String = "",
    val utteranceId: String? = null,
    val sessionFinal: Boolean = false
)

data class SpeakerAssignment(
    val speakerId: String,
    val speakerLabel: String,
    val switched: Boolean
)

data class ProsodySignal(
    val speechRate: Double?,
    val volume: Double?
)

@Singleton
class HeadsetManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "HeadsetManager"
        private const val MAX_CONNECT_RETRIES = 5
        private const val RETRY_INTERVAL_MS = 3_000L
    }

    private val _headsetState = MutableStateFlow(HeadsetState())
    val headsetState: StateFlow<HeadsetState> = _headsetState.asStateFlow()

    private val _asrResults = MutableStateFlow<List<AsrResult>>(emptyList())
    val asrResults: StateFlow<List<AsrResult>> = _asrResults.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _asrStatus = MutableStateFlow("等待连接")
    val asrStatus: StateFlow<String> = _asrStatus.asStateFlow()

    private val _asrErrorMessage = MutableStateFlow<String?>(null)
    val asrErrorMessage: StateFlow<String?> = _asrErrorMessage.asStateFlow()

    private val _speakerAssignments = MutableSharedFlow<SpeakerAssignment>(extraBufferCapacity = 32)
    val speakerAssignments: SharedFlow<SpeakerAssignment> = _speakerAssignments.asSharedFlow()

    private val _voiceEmotion = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val voiceEmotion: SharedFlow<String> = _voiceEmotion.asSharedFlow()

    private val _prosody = MutableSharedFlow<ProsodySignal>(extraBufferCapacity = 16)
    val prosody: SharedFlow<ProsodySignal> = _prosody.asSharedFlow()

    private var stableSpeakerId: String? = null
    private var stableSpeakerLabel: String = ""
    private var pendingSpeakerId: String? = null
    private var pendingSpeakerCount = 0

    private var asrListener: ((AsrResult) -> Unit)? = null
    private var recordStartTimeMs: Long = 0L
    private var asrRetryCount = 0
    private var currentPcmSavePath = ""
    private var isRetrying = false
    private var connectRetryCount = 0
    private var isConnecting = false
    private val connectHandler = Handler(Looper.getMainLooper())
    private var connectRetryRunnable: Runnable? = null
    private var sdkReady = false
    private var isInitializing = false

    // ===== API 凭证（从 BuildConfig 注入，构建期由 local.properties 注入） =====
    // local.properties 受 .gitignore 保护，真实密钥不会进入任何 git 仓库
    private val appKey = BuildConfig.VIAIM_APP_KEY
    private val appSecret = BuildConfig.VIAIM_API_KEY

    private val credentials = VHOCredentials.AppSecret(appKey, appSecret)

    // ── 连接监听 ──
    private val connectListener = object : OnConnectChangeListener {
        override fun onConnectChange(targetMac: String?, status: GaiaConnectStatus?, info: String?) {
            Log.d(TAG, "onConnectChange: mac=$targetMac status=$status info=$info")
            when (status) {
                GaiaConnectStatus.CONNECTING -> {
                    isConnecting = true
                    updateState { it.copy(statusText = "连接中…") }
                }
                GaiaConnectStatus.CONNECTED -> {
                    isConnecting = true
                    updateState {
                        it.copy(
                            isSppConnected = true,
                            statusText = "耳机已连接，等待SPP就绪…",
                            deviceMac = targetMac ?: ""
                        )
                    }
                    // initSBC 在 onConnectReady 中调用（与 Demo 一致）
                }
                GaiaConnectStatus.DISCONNECTED -> {
                    isConnecting = false
                    updateState { it.copy(isSppConnected = false, statusText = "已断开") }
                    scheduleRetryOrFallback("SPP连接已断开")
                }
                GaiaConnectStatus.CONNECT_ERROR -> {
                    isConnecting = false
                    val errDetail = VHOHeadsetConnectHelper.explainErrorCode(info)
                    val lastError = runCatching { VHOManager.lastConnectError() }.getOrNull().orEmpty()
                    Log.w(TAG, "连接失败: $errDetail lastConnectError=$lastError")
                    updateState {
                        it.copy(
                            isSppConnected = false,
                            lastConnectError = lastError.ifBlank { errDetail },
                            statusText = "连接失败 — ${errDetail.take(40)}"
                        )
                    }
                    scheduleRetryOrFallback(errDetail)
                }
                else -> {}
            }
        }

        override fun onConnectReady(targetMac: String?) {
            val verifiedNow = runCatching { VHOManager.isDeviceVerified() }.getOrDefault(false)
            Log.d(TAG, "onConnectReady: mac=$targetMac deviceVerified=$verifiedNow")
            isConnecting = false
            connectRetryCount = 0
            cancelConnectRetry()
            targetMac?.let { mac ->
                updateState {
                    it.copy(
                        deviceMac = mac,
                        isSppConnected = true,
                        isDeviceVerified = verifiedNow,
                        lastConnectError = "",
                        statusText = "耳机已就绪"
                    )
                }
            }
            // 设备校验通常比 onConnectReady 稍晚完成，延迟刷新 UI 状态
            if (!verifiedNow) {
                refreshDeviceVerification(0)
            }
            querySn()
            // 与 Demo 一致：SPP 就绪后初始化 SBC 音频通道
            initSbc()
            queryPower()
        }
    }

    private fun refreshDeviceVerification(attempt: Int) {
        connectHandler.postDelayed({
            val verified = runCatching { VHOManager.isDeviceVerified() }.getOrDefault(false)
            if (verified) {
                Log.d(TAG, "device verify refreshed: success=true")
                updateState { it.copy(isDeviceVerified = true) }
            } else if (attempt < 5 && _headsetState.value.isSppConnected) {
                refreshDeviceVerification(attempt + 1)
            } else {
                Log.w(TAG, "device verify refreshed: still=false attempt=$attempt")
            }
        }, if (attempt == 0) 400L else 800L)
    }

    private fun querySn() {
        VHOManager.getSN(object : OnResultListener<SNEntity> {
            override fun onResult(entity: SNEntity?) {
                entity ?: return
                val sn = listOfNotNull(
                    entity.left?.takeIf { it.isNotBlank() }?.let { "L:$it" },
                    entity.right?.takeIf { it.isNotBlank() }?.let { "R:$it" },
                    entity.box?.takeIf { it.isNotBlank() }?.let { "盒:$it" }
                ).joinToString(" ")
                if (sn.isNotBlank()) {
                    updateState { it.copy(deviceSn = sn) }
                }
            }

            override fun onError(code: Int, msg: String?) {
                Log.w(TAG, "getSN failed: $code $msg")
            }
        })
    }

    private fun scheduleRetryOrFallback(reason: String) {
        if (connectRetryCount >= MAX_CONNECT_RETRIES) {
            Log.w(TAG, "已达最大重试次数($MAX_CONNECT_RETRIES)，停止重连。原因: $reason")
            updateState {
                it.copy(statusText = "连接失败，请确认耳机已开机并在范围内")
            }
            return
        }

        // 第一次失败后尝试 BLE 扫描（而非 MAC 直连）
        if (connectRetryCount == 0) {
            Log.d(TAG, "MAC直连失败，回退到 BLE 扫描")
            updateState { it.copy(statusText = "正在扫描耳机…") }
            try {
                val ok = VHOManager.scanAndConnect(context, connectListener)
                if (!ok) {
                    Log.w(TAG, "BLE扫描未找到可匹配耳机")
                    updateState {
                        it.copy(
                            statusText = "未找到iFLYBUDS耳机，请确认:\n1. 耳机已开机并配对\n2. 耳机名称为\"iFLYBUDS\"开头"
                        )
                    }
                    return
                }
            } catch (e: Exception) {
                Log.e(TAG, "BLE扫描异常: ${e.message}", e)
            }
        }

        connectRetryCount++
        val delayMs = RETRY_INTERVAL_MS * connectRetryCount
        Log.d(TAG, "连接失败，${delayMs / 1000}s 后重试(第${connectRetryCount}次)")
        updateState {
            it.copy(statusText = "${reason.take(30)}，${delayMs / 1000}s后重试(${connectRetryCount}/${MAX_CONNECT_RETRIES})")
        }

        connectRetryRunnable = Runnable {
            Log.d(TAG, "执行重连尝试 #$connectRetryCount")
            scanAndConnect()
        }
        connectHandler.postDelayed(connectRetryRunnable!!, delayMs)
    }

    private fun cancelConnectRetry() {
        connectRetryRunnable?.let { connectHandler.removeCallbacks(it) }
        connectRetryRunnable = null
    }

    // ── 录音监听（文本流）──
    private val recordListener = object : VHORecordListener {
        override fun onTextStreamStarted(type: VHORecordType) {
            Log.d(TAG, "onTextStreamStarted: type=$type")
            _asrStatus.value = "转写已连接"
        }

        override fun onTextStreamSessionReady(type: VHORecordType, enabledAbilities: List<String>) {
            Log.d(TAG, "onTextStreamSessionReady: type=$type abilities=$enabledAbilities")
        }

        override fun onSpeakerDetected(event: VHOSpeakerEvent) {
            Log.d(
                TAG,
                "SPEAKER detected: seg=${event.segmentId} id=${event.speakerId} " +
                    "label=${event.speakerLabel} changed=${event.changed}"
            )
            handleSpeakerEvent(event)
        }

        override fun onSpeakerChanged(event: VHOSpeakerEvent) {
            Log.d(
                TAG,
                "SPEAKER changed: seg=${event.segmentId} id=${event.speakerId} " +
                    "label=${event.speakerLabel} changed=${event.changed}"
            )
            handleSpeakerEvent(event)
        }

        override fun onEmotionDetected(event: VHOEmotionDetectedEvent) {
            val emotion = event.emotion?.takeIf { it.isNotBlank() } ?: return
            Log.d(TAG, "EMOTION detected: seg=${event.segmentId} emotion=$emotion text=${event.text}")
            _voiceEmotion.tryEmit(emotion)
        }

        override fun onProsodyDetected(event: VHOProsodyDetectedEvent) {
            Log.d(
                TAG,
                "PROSODY detected: seg=${event.segmentId} rate=${event.speechRate} volume=${event.volume}"
            )
            if (event.speechRate == null && event.volume == null) return
            _prosody.tryEmit(
                ProsodySignal(
                    speechRate = event.speechRate,
                    volume = event.volume
                )
            )
        }

        override fun onTextStreamResult(result: VHOTextStreamResult) {
            val asrResult = AsrResult(
                text = result.text ?: "",
                isFinal = result.type == VHOTextStreamResultType.Final,
                beginTime = result.beginTime.toFloat(),
                endTime = result.endTime.toFloat(),
                sentenceId = result.sentenceId ?: "",
                utteranceId = result.utteranceId,
                sessionFinal = result.sessionFinal
            )
            Log.d(
                TAG,
                "ASR: ${if (asrResult.isFinal) "FINAL" else "PARTIAL"} " +
                    "sessionFinal=${asrResult.sessionFinal} " +
                    "sentenceId=${result.sentenceId} utteranceId=${result.utteranceId} text=${asrResult.text}"
            )

            if (asrResult.isFinal) {
                _asrResults.value = _asrResults.value + asrResult
                _partialText.value = ""
            } else {
                _partialText.value = asrResult.text
            }
            asrListener?.invoke(asrResult)
        }

        override fun onTextStreamEnded(type: VHORecordType, error: VHOError?) {
            Log.d(TAG, "onTextStreamEnded: type=$type error=$error")
            _asrStatus.value = if (error == null) "转写结束" else "转写异常"
        }

        override fun onTextStreamStartFailed(type: VHORecordType, error: VHOError) {
            val errMsg = "转写启动失败: ${error.message} (code=${error.code})"
            Log.e(TAG, "onTextStreamStartFailed: type=$type error=$errMsg retryCount=$asrRetryCount")

            // 自动重试：网络抖动导致 session 创建失败时，最多重试 2 次
            if (asrRetryCount < 2) {
                asrRetryCount++
                _asrStatus.value = "转写连接失败，正在重试($asrRetryCount/2)…"
                _asrErrorMessage.value = errMsg

                // 停止当前录音，延迟后重试
                try {
                    runCatching { VHOManager.stopLiveRecord() }
                } catch (_: Exception) {}

                Thread {
                    try {
                        Thread.sleep(1500)
                        isRetrying = true
                        startRecording(currentPcmSavePath)
                        isRetrying = false
                    } catch (e: Exception) {
                        Log.e(TAG, "ASR retry failed: ${e.message}", e)
                        isRetrying = false
                        _asrStatus.value = "转写启动失败"
                        _asrErrorMessage.value = "重试失败: ${e.message}"
                    }
                }.start()
                return
            }

            _asrStatus.value = "转写启动失败"
            _asrErrorMessage.value = "$errMsg（已重试${asrRetryCount}次，请检查网络后重新开始录音）"
            asrRetryCount = 0
        }
    }

    /**
     * SDK 的 speaker-id 在单人场景下可能短暂误判为新说话人。
     * 只有同一个新 speaker 连续出现两句话才真正切换；否则归入当前说话人。
     */
    private fun handleSpeakerEvent(event: VHOSpeakerEvent) {
        val id = event.speakerId?.takeIf { it.isNotBlank() }
            ?: event.speakerLabel?.takeIf { it.isNotBlank() }
            ?: return
        val label = event.speakerLabel?.takeIf { it.isNotBlank() } ?: "Speaker $id"
        val stable = stableSpeakerId

        val assignment = when {
            stable == null -> {
                stableSpeakerId = id
                stableSpeakerLabel = label
                pendingSpeakerId = null
                pendingSpeakerCount = 0
                SpeakerAssignment(id, label, switched = true)
            }
            id == stable -> {
                pendingSpeakerId = null
                pendingSpeakerCount = 0
                SpeakerAssignment(stable, stableSpeakerLabel, switched = false)
            }
            pendingSpeakerId == id -> {
                pendingSpeakerCount++
                if (pendingSpeakerCount >= 2) {
                    stableSpeakerId = id
                    stableSpeakerLabel = label
                    pendingSpeakerId = null
                    pendingSpeakerCount = 0
                    SpeakerAssignment(id, label, switched = true)
                } else {
                    SpeakerAssignment(stable, stableSpeakerLabel, switched = false)
                }
            }
            else -> {
                pendingSpeakerId = id
                pendingSpeakerCount = 1
                SpeakerAssignment(stable, stableSpeakerLabel, switched = false)
            }
        }
        Log.d(TAG, "speaker assignment: id=${assignment.speakerId} switched=${assignment.switched}")
        _speakerAssignments.tryEmit(assignment)
    }

    // ── 初始化 ──
    fun initialize() {
        if (isInitializing) {
            Log.d(TAG, "initialize already running, skipped")
            return
        }
        isInitializing = true
        updateState { it.copy(statusText = "正在初始化SDK…") }
        try {
            // 与 Demo 保持一致：使用 Auto 策略进行设备校验
            VHOManager.initialize(
                context = context.applicationContext,
                appKey = appKey,
                appSecret = appSecret,
                deviceVerifyPolicy = VHODeviceVerifyPolicy.Auto
            ) { success, info, error ->
                isInitializing = false
                val services = info?.enabledServiceIds?.joinToString(", ").orEmpty()
                val hasTextStream = info?.hasTextStream == true
                Log.d(
                    TAG,
                    "SDK initialize: success=$success services=[$services] hasTextStream=$hasTextStream error=$error"
                )
                sdkReady = true
                if (success) {
                    val statusMsg = if (hasTextStream) "初始化完成，耳机连接后自动接入"
                        else "初始化完成，但text-stream未开通"
                    updateState {
                        it.copy(
                            isAppVerified = true,
                            enabledServices = services,
                            hasTextStream = hasTextStream,
                            authError = error,
                            statusText = statusMsg
                        )
                    }
                    if (!hasTextStream) {
                        Log.w(TAG, "⚠ text-stream 服务未开通！请检查控制台 AppKey 配置")
                        _asrStatus.value = "text-stream未开通"
                        _asrErrorMessage.value = "text-stream服务未开通，请联系管理员在控制台开通"
                    }
                    // 对齐 Demo：初始化完成后自动检查并连接（如果耳机已配对）
                    tryAutoConnect()
                } else {
                    updateState {
                        it.copy(
                            isAppVerified = false,
                            enabledServices = services,
                            hasTextStream = hasTextStream,
                            authError = error,
                            statusText = "凭证验证失败，请点击连接耳机"
                        )
                    }
                    Log.w(TAG, "凭证验证失败: $error，继续尝试连接耳机")
                }
            }
        } catch (e: Exception) {
            isInitializing = false
            Log.e(TAG, "SDK initialize exception: ${e.message}", e)
            sdkReady = true  // 允许后续重试（对齐 Demo）
            updateState { it.copy(statusText = "初始化异常: ${e.message}") }
        }

        // 注册蓝牙状态广播
        registerBluetoothReceiver()
        // 同步当前蓝牙状态
        checkBluetoothState()
    }

    fun scanAndConnect() {
        // 手动触发时重置重试计数
        connectRetryCount = 0
        cancelConnectRetry()

        // ① SDK 初始化检查（对齐 Demo）
        if (!sdkReady) {
            updateState { it.copy(statusText = "SDK初始化中，请稍候…") }
            Log.w(TAG, "SDK未就绪，暂不连接")
            return
        }

        // ② 使用 SDK 的蓝牙状态检查（对齐 Demo，非系统 BluetoothAdapter）
        if (!VHOManager.isBluetoothEnabled()) {
            checkBluetoothState()
            updateState { it.copy(statusText = "请先开启手机蓝牙") }
            Log.w(TAG, "VHOManager.isBluetoothEnabled() = false")
            return
        }

        if (VHOManager.isConnectSPP()) {
            updateState { it.copy(isSppConnected = true, statusText = "耳机已就绪") }
            return
        }

        // 检查运行时权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED
            ) {
                updateState { it.copy(statusText = "请授予蓝牙权限") }
                Log.w(TAG, "BLUETOOTH_CONNECT permission not granted")
                return
            }
        }

        // 优先尝试 MAC 直连（已配对设备）
        val bondedDevices = VHOHeadsetConnectHelper.listBondedDevices(context)
        val preferred = bondedDevices
            .firstOrNull { it.autoMatchByPrefix }
            ?: bondedDevices.firstOrNull()

        if (preferred != null) {
            updateState {
                it.copy(
                    deviceName = preferred.name,
                    deviceMac = preferred.mac,
                    statusText = "正在连接 ${preferred.name}…"
                )
            }
            Log.d(TAG, "MAC直连: ${preferred.name} ${preferred.mac}")
            Log.d(TAG, "配对设备: ${bondedDevices.map { "${it.name}(${it.mac})" }}")
            isConnecting = true

            try {
                VHOManager.connectSPP(preferred.mac, connectListener)
            } catch (e: Exception) {
                Log.e(TAG, "MAC直连异常: ${e.message}，回退BLE扫描")
                updateState { it.copy(statusText = "正在扫描耳机…") }
                VHOManager.scanAndConnect(context, connectListener)
            }
        } else {
            updateState { it.copy(statusText = "未找到耳机，正在扫描…") }
            Log.d(TAG, "无已配对设备，尝试BLE扫描")
            try {
                val ok = VHOManager.scanAndConnect(context, connectListener)
                if (!ok) {
                    Log.w(TAG, "BLE扫描未找到可匹配耳机（前缀: ${VHOHeadsetConnectHelper.AUTO_NAME_PREFIX}）")
                    updateState {
                        it.copy(
                            statusText = "未找到iFLYBUDS耳机，请确认:\n1. 耳机已开机并配对\n2. 耳机名称为\"iFLYBUDS\"开头"
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "BLE扫描失败: ${e.message}", e)
                updateState { it.copy(statusText = "扫描失败，请检查蓝牙配对") }
            }
        }
    }

    fun isSppConnected(): Boolean = VHOManager.isConnectSPP()

    /**
     * 对齐 Demo startAutoReconnect：初始化完成后自动检查已配对的 iFLYBUDS 耳机并连接。
     * 如果系统蓝牙已经连着耳机，会由 ACL 广播触发；此处兜底处理已配对但未触发广播的情况。
     */
    private fun tryAutoConnect() {
        if (!sdkReady || !VHOManager.isBluetoothEnabled() || VHOManager.isConnectSPP()) return
        val bonded = VHOHeadsetConnectHelper.listBondedDevices(context)
        val matched = bonded.firstOrNull { it.autoMatchByPrefix }
        if (matched != null) {
            Log.d(TAG, "tryAutoConnect: 检测到已配对iFLYBUDS，自动连接")
            updateState {
                it.copy(
                    deviceName = matched.name,
                    deviceMac = matched.mac,
                    statusText = "自动连接耳机中…"
                )
            }
            connectHandler.postDelayed({ scanAndConnect() }, 500L)
        }
    }

    // ── 蓝牙状态同步 ──

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    Log.d(TAG, "Bluetooth state changed: enabled=$enabled")
                    updateState { it.copy(isBluetoothEnabled = enabled) }
                    if (enabled && !isSppConnected()) {
                        Log.d(TAG, "Bluetooth turned on, attempting auto-connect")
                        scanAndConnect()
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.let {
                        val name = it.name ?: "未知"
                        Log.d(TAG, "ACL connected: $name ${it.address}")
                        // 只对 iFLYBUDS 耳机自动连接
                        if (name.startsWith(VHOHeadsetConnectHelper.AUTO_NAME_PREFIX)) {
                            updateState { state ->
                                state.copy(
                                    deviceName = name,
                                    deviceMac = it.address,
                                    statusText = "检测到$name，1s后自动接入…"
                                )
                            }
                            // 延迟 1 秒，等系统蓝牙连接稳定后再建立 SPP
                            connectHandler.postDelayed({
                                if (!isSppConnected()) {
                                    Log.d(TAG, "ACL自动触发SPP连接: $name")
                                    scanAndConnect()
                                }
                            }, 1_000L)
                        }
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.let {
                        val name = it.name ?: "未知"
                        Log.d(TAG, "ACL disconnected: $name ${it.address}")
                        // 只处理当前已连接的耳机
                        if (_headsetState.value.deviceMac.equals(it.address, ignoreCase = true)) {
                            cancelConnectRetry()
                            connectRetryCount = 0
                            updateState { it.copy(isSppConnected = false, statusText = "耳机已断开") }
                        }
                    }
                }
            }
        }
    }

    private fun registerBluetoothReceiver() {
        try {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(bluetoothReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(bluetoothReceiver, filter)
            }
            Log.d(TAG, "Bluetooth receiver registered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register Bluetooth receiver: ${e.message}")
        }
    }

    fun checkBluetoothState() {
        try {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = manager?.adapter
            val enabled = adapter?.isEnabled == true
            updateState { it.copy(isBluetoothEnabled = enabled) }
            Log.d(TAG, "Bluetooth state synced: enabled=$enabled")
        } catch (e: Exception) {
            Log.e(TAG, "checkBluetoothState failed: ${e.message}")
        }
    }

    fun unregisterBluetoothReceiver() {
        try {
            context.unregisterReceiver(bluetoothReceiver)
        } catch (_: Exception) {}
    }

    fun isAppVerified(): Boolean = VHOManager.isAppVerified()

    fun isReadyForRecording(): Boolean = isSppConnected()  // SPP连接即可录音

    private fun initSbc() {
        try {
            VHOManager.initSBC()
            Log.d(TAG, "SBC initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "SBC init failed: ${e.message}", e)
        }
    }

    // ── 录音控制 ──

    /**
     * 开始录音。严格匹配 Demo 的调用顺序：
     * ① initSBC → ② configure → ③ setRecordListener → ④ initSBC → ⑤ startLiveRecord
     * 注意：Demo 不调用 setPcmListener，避免干扰 ASR 回调
     */
    fun startRecording(pcmSavePath: String) {
        // 检查 SDK 凭证是否已验证
        if (!VHOManager.isAppVerified()) {
            Log.w(TAG, "startRecording blocked: SDK 凭证未就绪，尝试重新初始化")
            _asrStatus.value = "正在重新校验凭证…"
            _asrErrorMessage.value = "开放平台凭证状态已失效，正在重新校验，请稍后重试"
            initialize()
            return
        }

        recordStartTimeMs = System.currentTimeMillis()
        currentPcmSavePath = pcmSavePath
        if (!isRetrying) asrRetryCount = 0
        _asrResults.value = emptyList()
        _partialText.value = ""
        _asrStatus.value = "等待转写连接…"
        _asrErrorMessage.value = null
        stableSpeakerId = null
        stableSpeakerLabel = ""
        pendingSpeakerId = null
        pendingSpeakerCount = 0

        try {
            // ① 初始化 SBC
            runCatching { VHOManager.initSBC() }
                .onFailure { Log.w(TAG, "initSBC (pre) failed: ${it.message}") }

            // ② configure（与官方 Demo 一致：使用 SDK 内置设备校验）
            VHOManager.configure(
                VHOManagerConfig(
                    credentials = credentials,
                    deviceVerifyPolicy = VHODeviceVerifyPolicy.Auto,
                    productModel = null,
                    abilities = listOf(
                        VHOTextStreamAbility.SPEAKER_ID,
                        VHOTextStreamAbility.EMOTION_ID,
                        VHOTextStreamAbility.PROSODY
                    ),
                    pcmSavePath = pcmSavePath,
                    sampleRate = 16000,
                    chunkMs = 200,
                    textStreamEnabled = true,
                    enableSpeakerChannel = false,
                )
            )
            Log.d(TAG, "Configure done, pcm=$pcmSavePath textStream=true verifyPolicy=Auto")

            // ③ 设置录音监听（文本流回调）
            VHOManager.setRecordListener(recordListener)

            // ④ 初始化 SBC + 启动录音
            val ok = runCatching {
                runCatching { VHOManager.initSBC() }
                VHOManager.startLiveRecord()
            }
            if (ok.isSuccess) {
                updateState { it.copy(isRecording = true, statusText = "录音中…") }
                Log.d(TAG, "Recording started successfully")
            } else {
                val msg = ok.exceptionOrNull()?.message
                Log.e(TAG, "startLiveRecord failed: $msg")
                _asrStatus.value = "录音启动失败"
                _asrErrorMessage.value = "录音启动失败: $msg"
                updateState { it.copy(isRecording = false, statusText = "录音启动失败: $msg") }
            }
        } catch (e: Exception) {
            Log.e(TAG, "startRecording failed: ${e.message}", e)
            _asrStatus.value = "录音启动异常"
            _asrErrorMessage.value = "录音启动异常: ${e.message}"
            updateState { it.copy(isRecording = false, statusText = "录音启动失败: ${e.message}") }
        }
    }

    fun stopRecording() {
        try {
            VHOManager.stopLiveRecord()
            updateState { it.copy(isRecording = false, statusText = "录音已停止") }
            Log.d(TAG, "Recording stopped")
        } catch (e: Exception) {
            Log.e(TAG, "stopRecording failed: ${e.message}", e)
            updateState { it.copy(isRecording = false, statusText = "停止录音异常") }
        }
    }

    /**
     * 短时耳机语音提问。SDK 的文本流只能挂在现场录音会话上，
     * 因此这里启动一次不落盘的临时录音，拿到第一句 final 后立即停止。
     */
    suspend fun listenForQuestion(timeoutMs: Long = 8_000L): Result<String> =
        suspendCancellableCoroutine { continuation ->
            if (_headsetState.value.isRecording) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(Exception("正在查房录音，无法同时提问")))
                }
                return@suspendCancellableCoroutine
            }
            if (!isSppConnected()) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(Exception("请先连接耳机")))
                }
                return@suspendCancellableCoroutine
            }
            if (!runCatching { VHOManager.isAppVerified() }.getOrDefault(false)) {
                if (continuation.isActive) {
                    continuation.resume(Result.failure(Exception("开放平台凭证未就绪")))
                }
                return@suspendCancellableCoroutine
            }

            var finished = false
            var timeoutRunnable: Runnable? = null

            fun finish(result: Result<String>) {
                if (finished) return
                finished = true
                timeoutRunnable?.let { connectHandler.removeCallbacks(it) }
                runCatching { VHOManager.stopLiveRecord() }
                runCatching { VHOManager.setRecordListener(null) }
                if (continuation.isActive) continuation.resume(result)
            }

            timeoutRunnable = Runnable {
                finish(Result.failure(Exception("没有听到问题，请再试一次")))
            }

            val listener = object : VHORecordListener {
                override fun onTextStreamStarted(type: VHORecordType) {
                    Log.d(TAG, "query text stream started")
                }

                override fun onTextStreamResult(result: VHOTextStreamResult) {
                    if (result.type == VHOTextStreamResultType.Final) {
                        val text = result.text?.trim().orEmpty()
                        if (text.isNotBlank()) {
                            Log.d(TAG, "query recognized: $text")
                            finish(Result.success(text))
                        }
                    }
                }

                override fun onTextStreamEnded(type: VHORecordType, error: VHOError?) {
                    if (!finished) {
                        finish(Result.failure(Exception(error?.message ?: "语音会话已结束")))
                    }
                }

                override fun onTextStreamStartFailed(type: VHORecordType, error: VHOError) {
                    finish(Result.failure(Exception("语音识别启动失败: ${error.message}")))
                }
            }

            try {
                VHOManager.configure(
                    VHOManagerConfig(
                        credentials = credentials,
                        deviceVerifyPolicy = VHODeviceVerifyPolicy.Auto,
                        productModel = null,
                        abilities = emptyList(),
                        pcmSavePath = null,
                        sampleRate = 16000,
                        chunkMs = 200,
                        textStreamEnabled = true,
                        enableSpeakerChannel = false
                    )
                )
                runCatching { VHOManager.initSBC() }
                VHOManager.setRecordListener(listener)
                VHOManager.startLiveRecord()
                timeoutRunnable?.let { connectHandler.postDelayed(it, timeoutMs) }
                continuation.invokeOnCancellation {
                    finish(Result.failure(Exception("已取消")))
                }
            } catch (e: Exception) {
                finish(Result.failure(e))
            }
        }

    fun setAsrListener(listener: (AsrResult) -> Unit) {
        asrListener = listener
    }

    fun getPcmFilePath(): String = currentPcmSavePath

    fun getRecordDurationMs(): Long =
        if (_headsetState.value.isRecording) System.currentTimeMillis() - recordStartTimeMs else 0L

    fun hasWiredHeadset(): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                .any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES }
        } else {
            @Suppress("DEPRECATION")
            audioManager.isWiredHeadsetOn()
        }
    }

    /**
     * 页面退出时调用：只清理本页状态，不调用 VHOManager.release()。
     * 1.1.0 的 release 会清空鉴权/文本流会话，导致再次进入录音页时
     * isAppVerified=false；这里保留 SDK 与蓝牙广播，保证可以连续录音。
     */
    fun releaseForScreen() {
        cancelConnectRetry()
        updateState { it.copy(isRecording = false) }
    }

    /** 进程退出时调用：完整释放 SDK 与蓝牙广播。 */
    fun destroy() {
        cancelConnectRetry()
        unregisterBluetoothReceiver()
        try { VHOManager.release() } catch (_: Exception) {}
        try { VHOManager.destroy() } catch (_: Exception) {}
    }

    private fun queryPower() {
        VHOManager.getPowerPositionConnection(object : OnResultListener<PowerEntity> {
            override fun onResult(entity: PowerEntity?) {
                entity ?: return
                updateState {
                    it.copy(
                        leftPower = entity.leftPowerValue,
                        rightPower = entity.rightPowerValue,
                        deviceMac = entity.mac ?: it.deviceMac
                    )
                }
            }
            override fun onError(code: Int, msg: String?) {
                Log.e(TAG, "Power query failed: $code $msg")
            }
        })
    }

    private fun updateState(transform: (HeadsetState) -> HeadsetState) {
        _headsetState.value = transform(_headsetState.value)
    }
}