package com.example.wardround.sdk

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.vision.headset.open.VHOError
import com.vision.headset.open.VHOManager
import com.vision.headset.open.VHOTtsClient
import com.vision.headset.open.VHOTtsListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 耳机语音输出。使用 VisionHeadsetOpen 自带 TTS（开通 text-stream 即具备 tts-stream），
 * 下行 PCM 用 AudioTrack 播放，蓝牙耳机连接时会走耳机音频通道。
 */
@Singleton
class TtsManager @Inject constructor() {

    companion object {
        private const val TAG = "TtsManager"
        private const val SAMPLE_RATE = 16000
    }

    private val main = Handler(Looper.getMainLooper())
    private var client: VHOTtsClient? = null
    private var player: PcmPlayer? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    fun speak(text: String) {
        if (text.isBlank()) return
        main.post { startAndSpeak(text) }
    }

    fun stop() {
        main.post { stopInternal() }
    }

    private fun startAndSpeak(text: String) {
        if (!runCatching { VHOManager.isAppVerified() }.getOrDefault(false)) {
            Log.w(TAG, "TTS skipped: SDK not verified")
            return
        }
        stopInternal()
        val pcmPlayer = PcmPlayer()
        player = pcmPlayer
        pcmPlayer.start()
        try {
            val c = VHOManager.createTtsClient(
                listener = object : VHOTtsListener {
                    override fun onTtsStarted() {
                        _isSpeaking.value = true
                        client?.synthesize(text, "zh")
                    }

                    override fun onTtsUtteranceStart(utteranceId: String?, lang: String?, textLen: Int) {
                        Log.d(TAG, "tts start id=$utteranceId len=$textLen")
                    }

                    override fun onTtsAudio(pcm: ByteArray) {
                        player?.write(pcm)
                    }

                    override fun onTtsUtteranceDone(utteranceId: String?, bytesSent: Int, lang: String?) {
                        // 合成完成 ≠ 播放完成：让 AudioTrack 把队列播完再释放
                        Log.d(TAG, "tts utterance done bytes=$bytesSent")
                        player?.finish { completePlayback() } ?: completePlayback()
                    }

                    override fun onTtsCancelled(utteranceId: String?) {
                        stopInternal()
                    }

                    override fun onTtsEnded(error: VHOError?) {
                        if (error != null) Log.w(TAG, "tts ended with error: ${error.code} ${error.message}")
                        player?.finish { completePlayback() } ?: completePlayback()
                    }

                    override fun onTtsStartFailed(error: VHOError) {
                        Log.e(TAG, "tts start failed: ${error.code} ${error.message}")
                        stopInternal()
                    }
                },
                lang = "zh",
                sampleRate = SAMPLE_RATE
            )
            client = c
            c.start()
        } catch (e: Exception) {
            Log.e(TAG, "createTtsClient failed: ${e.message}", e)
            stopInternal()
        }
    }

    private fun completePlayback() {
        runCatching { client?.stop() }
        runCatching { client?.release() }
        client = null
        player = null
        _isSpeaking.value = false
    }

    private fun stopInternal() {
        runCatching { client?.stop() }
        runCatching { client?.release() }
        client = null
        player?.stop()
        player = null
        _isSpeaking.value = false
    }
}

/** 流式播放 pcm_s16le / mono / 16kHz。 */
private class PcmPlayer(
    private val sampleRate: Int = 16000,
    private val channels: Int = 1
) {
    private val queue = LinkedBlockingQueue<ByteArray>()
    private val running = AtomicBoolean(false)
    private val finishing = AtomicBoolean(false)
    private val callbackDone = AtomicBoolean(false)
    private var writtenFrames = 0L
    private var drainedCallback: (() -> Unit)? = null
    private var track: AudioTrack? = null
    private var worker: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        val channelConfig = if (channels == 1) {
            AudioFormat.CHANNEL_OUT_MONO
        } else {
            AudioFormat.CHANNEL_OUT_STEREO
        }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            channelConfig,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate * 2 / 5)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(channelConfig)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = t
        t.play()
        worker = Thread({
            try {
                while (running.get()) {
                    val chunk = queue.poll(200, TimeUnit.MILLISECONDS) ?: continue
                    if (chunk.isEmpty()) {
                        if (finishing.get()) break
                        continue
                    }
                    var offset = 0
                    while (offset < chunk.size && running.get()) {
                        val written = t.write(chunk, offset, chunk.size - offset)
                        if (written < 0) break
                        offset += written
                        writtenFrames += written.toLong() / (2L * channels)
                    }
                }
                if (finishing.get() && running.get()) {
                    // 等 AudioTrack 真正播完队列里的音频，再释放
                    val deadline = android.os.SystemClock.elapsedRealtime() + 4_000L
                    while (running.get() && android.os.SystemClock.elapsedRealtime() < deadline) {
                        val position = runCatching { t.playbackHeadPosition.toLong() }
                            .getOrDefault(writtenFrames)
                        if (position >= writtenFrames) break
                        Thread.sleep(40)
                    }
                }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                runCatching {
                    t.stop()
                    t.release()
                }
                if (track === t) track = null
                if (callbackDone.compareAndSet(false, true)) {
                    drainedCallback?.invoke()
                }
            }
        }, "WardRoundPcmPlayer").also { it.start() }
    }

    fun write(pcm: ByteArray) {
        if (!running.get() || finishing.get() || pcm.isEmpty()) return
        queue.offer(pcm.copyOf())
    }

    /** 通知“不会再有音频”，等队列与 AudioTrack 播完后回调。 */
    fun finish(onDrained: () -> Unit) {
        if (!running.get()) {
            if (callbackDone.compareAndSet(false, true)) onDrained()
            return
        }
        drainedCallback = onDrained
        if (finishing.compareAndSet(false, true)) {
            queue.offer(ByteArray(0))
        }
    }

    fun stop() {
        drainedCallback = null
        callbackDone.set(true)
        if (!running.compareAndSet(true, false)) return
        queue.offer(ByteArray(0))
        worker?.interrupt()
        worker = null
        runCatching {
            track?.stop()
            track?.release()
        }
        track = null
        queue.clear()
    }
}
