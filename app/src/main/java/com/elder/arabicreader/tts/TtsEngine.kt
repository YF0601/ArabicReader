package com.elder.arabicreader.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 离线阿拉伯语 TTS 引擎。
 * 基于 sherpa-onnx + Piper ar_JO-kareem-medium 模型，全程本地合成，无网络、无密钥。
 */
class TtsEngine(private val context: Context) {

    private var tts: OfflineTts? = null
    private var audioTrack: AudioTrack? = null
    @Volatile
    private var isPlaying = false
    // 会话 ID：每次发起新的朗读 +1。stop() 通过递增它来打断当前朗读，
    // 避免用 boolean 标志在"读两遍"场景下被中途重置的问题。
    @Volatile
    private var sessionId = 0

    private val modelDir: File
        get() = File(context.filesDir, "tts/ar_JO-kareem-medium")

    /** 将 assets 中的 TTS 模型复制到 app 私有目录（仅首次） */
    private fun prepareModel() {
        if (File(modelDir, "ar_JO-kareem-medium.onnx").exists()) return

        modelDir.mkdirs()

        // 复制 onnx 模型
        context.assets.open("tts/ar_JO-kareem-medium.onnx").use { input ->
            FileOutputStream(File(modelDir, "ar_JO-kareem-medium.onnx")).use { output ->
                input.copyTo(output)
            }
        }

        // 复制 tokens.txt
        context.assets.open("tts/tokens.txt").use { input ->
            FileOutputStream(File(modelDir, "tokens.txt")).use { output ->
                input.copyTo(output)
            }
        }

        // 复制 espeak-ng-data 目录
        copyAssetDir("tts/espeak-ng-data", File(modelDir, "espeak-ng-data"))
    }

    private fun copyAssetDir(assetPath: String, targetDir: File) {
        targetDir.mkdirs()
        val files = context.assets.list(assetPath) ?: return
        for (file in files) {
            val newPath = "$assetPath/$file"
            val target = File(targetDir, file)
            val children = context.assets.list(newPath)
            if (children.isNullOrEmpty()) {
                context.assets.open(newPath).use { input ->
                    FileOutputStream(target).use { output -> input.copyTo(output) }
                }
            } else {
                copyAssetDir(newPath, target)
            }
        }
    }

    /** 初始化引擎（耗时操作，请在后台线程调用） */
    suspend fun init(): Boolean = withContext(Dispatchers.IO) {
        if (tts != null) return@withContext true
        try {
            prepareModel()

            val vitsConfig = OfflineTtsVitsModelConfig(
                model = File(modelDir, "ar_JO-kareem-medium.onnx").absolutePath,
                tokens = File(modelDir, "tokens.txt").absolutePath,
                lexicon = "",
                dataDir = File(modelDir, "espeak-ng-data").absolutePath,
            )
            val modelConfig = OfflineTtsModelConfig(
                vits = vitsConfig,
                numThreads = 2,
                debug = false,
                provider = "cpu",
            )
            val config = OfflineTtsConfig(
                model = modelConfig,
                ruleFsts = "",
                ruleFars = "",
                maxNumSentences = 1,
            )
            tts = OfflineTts(config = config)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 合成阿拉伯语文本为音频。
     * @param text 阿拉伯语文本
     * @param speed 语速倍率：0.3 / 0.5 / 0.7 / 1.0
     */
    suspend fun synthesize(text: String, speed: Float): GeneratedAudio? = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext null
        if (tts == null && !init()) return@withContext null
        try {
            tts?.generate(text = text, sid = 0, speed = speed)
        } catch (e: Exception) {
            null
        }
    }

    /** 播放合成音频（阻塞直到播放完成或被 stop 打断） */
    private suspend fun play(audio: GeneratedAudio, mySession: Int) = withContext(Dispatchers.IO) {
        isPlaying = true
        try {
            val sampleRate = audio.sampleRate
            val bufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_FLOAT,
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize.coerceAtLeast(audio.samples.size * 4))
                .setTransferMode(AudioTrack.MODE_ONCE)
                .build()

            audioTrack = track
            track.play()
            track.write(audio.samples, 0, audio.samples.size, AudioTrack.WRITE_BLOCKING)

            // 等待播放完成（按采样数估算时长 + 余量）
            val durationMs = (audio.samples.size.toLong() * 1000 / sampleRate) + 200
            val deadline = System.currentTimeMillis() + durationMs
            while (System.currentTimeMillis() < deadline && isPlaying && sessionId == mySession) {
                delay(50)
            }

            try {
                track.stop()
                track.release()
            } catch (e: Exception) { /* ignore */ }
            audioTrack = null
        } catch (e: Exception) {
            // 播放失败不崩溃，静默处理
        } finally {
            isPlaying = false
        }
    }

    /**
     * 朗读单个词：固定 0.5 倍速，读 2 遍，中间停顿 0.8 秒。
     */
    suspend fun speakWordTwice(word: String) {
        val mySession = ++sessionId
        val audio = synthesize(word, 0.5f) ?: return
        if (sessionId != mySession) return // 合成期间被 stop
        play(audio, mySession)
        if (sessionId != mySession) return
        delay(800)
        if (sessionId != mySession) return
        play(audio, mySession)
    }

    /** 朗读整行：使用当前选定语速，读 1 遍 */
    suspend fun speakLine(line: String, speed: Float) {
        val mySession = ++sessionId
        val audio = synthesize(line, speed) ?: return
        if (sessionId != mySession) return
        play(audio, mySession)
    }

    /** 停止当前朗读 */
    fun stop() {
        sessionId++ // 使所有进行中的朗读会话失效
        isPlaying = false
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) { /* ignore */ }
        audioTrack = null
    }

    /** 释放资源 */
    fun release() {
        stop()
        tts?.release()
        tts = null
    }
}
