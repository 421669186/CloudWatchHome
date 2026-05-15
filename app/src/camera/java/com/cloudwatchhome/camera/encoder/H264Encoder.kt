package com.cloudwatchhome.camera.encoder

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.view.Surface
import kotlinx.coroutines.*

/**
 * H.264 硬件编码器
 *
 * 使用 MediaCodec 进行 H.264 硬编码，输出 NAL 单元供 WebRTC 发送。
 * 通过 Surface 输入原始帧（与 Camera2/WebRTC VideoSource 对接），
 * 通过回调输出编码后的数据。
 *
 * 使用方式:
 * ```
 * val encoder = H264Encoder(640, 480, 30, bitrateKbps = 1500) { buffer, info ->
 *     // 将编码数据发送到 WebRTC 或存储
 * }
 * encoder.start()
 * val inputSurface = encoder.inputSurface
 * // 将 Surface 传给 Camera2 或 VirtualDisplay
 * encoder.stop()
 * ```
 */
class H264Encoder(
    private val width: Int = 640,
    private val height: Int = 480,
    private val frameRate: Int = 30,
    private val bitrateKbps: Int = 1500,
    private val iFrameIntervalSec: Int = 2,
    private val onEncodedData: (java.nio.ByteBuffer, MediaCodec.BufferInfo) -> Unit
) {
    private var mediaCodec: MediaCodec? = null
    private var isRunning = false
    private var outputFormatReady = false

    val inputSurface: Surface
        get() = mediaCodec?.createInputSurface()
            ?: throw IllegalStateException("Encoder not started. Call start() first.")

    /**
     * 启动编码器
     */
    fun start() {
        if (isRunning) return

        val format = MediaFormat.createVideoFormat(
            MediaFormat.MIME_TYPE_AVC, // H.264
            width, height
        ).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrateKbps * 1000)
            setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, iFrameIntervalSec)

            // 编码复杂度/速度平衡
            setInteger(MediaFormat.KEY_COMPLEXITY,
                MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
        }

        mediaCodec = MediaCodec.createEncoderByType(MediaFormat.MIME_TYPE_AVC)
        mediaCodec?.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        mediaCodec?.start()
        isRunning = true

        // 启动输出处理协程
        CoroutineScope(Dispatchers.IO + Job()).launch {
            drainOutput()
        }
    }

    /**
     * 停止编码器
     */
    fun stop() {
        isRunning = false
        try {
            mediaCodec?.stop()
            mediaCodec?.release()
        } catch (e: Exception) {
            // 忽略已停止状态下的异常
        }
        mediaCodec = null
        outputFormatReady = false
    }

    /**
     * 持续读取编码输出
     */
    private suspend fun drainOutput() {
        val codec = mediaCodec ?: return
        val bufferInfo = MediaCodec.BufferInfo()

        while (isRunning) {
            // 超时 10ms，避免阻塞
            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)

            when {
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    outputFormatReady = true
                    // SPS/PPS 等 CSD 数据可从 outputFormat 中获取
                }
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    delay(5) // 短暂等待后重试
                }
                outputIndex >= 0 -> {
                    val outputBuffer = codec.getOutputBuffer(outputIndex)
                    if (outputBuffer != null && bufferInfo.size > 0) {
                        onEncodedData(outputBuffer, bufferInfo)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                }
            }
        }
    }
}
