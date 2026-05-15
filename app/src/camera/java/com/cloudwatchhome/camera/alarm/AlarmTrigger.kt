package com.cloudwatchhome.camera.alarm

import android.graphics.Bitmap
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * 告警触发器 — 运动检测确认后上报
 *
 * 职责：
 * - 接收运动检测回调（包含当前帧 Bitmap）
 * - 压缩截图为 JPEG
 * - 通过 HTTP POST 上报信令服务器 /device/alert/trigger
 * - 支持本地缓存（断网时暂存，恢复后批量上传）
 *
 * 使用方式:
 * ```
 * val alarmTrigger = AlarmTrigger(context, signalingServerUrl, deviceId)
 * motionDetector.onMotionDetected = { bitmap ->
 *     alarmTrigger.trigger(bitmap)
 * }
 * ```
 */
class AlarmTrigger(
    private val context: android.content.Context,
    private val signalingServerUrl: String,
    private val deviceId: String,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + Job())
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    private val pendingAlerts = mutableListOf<PendingAlert>()
    private val maxPendingAlerts = 50
    private var isUploading = false

    /**
     * 触发告警上报
     */
    fun trigger(frame: Bitmap) {
        scope.launch {
            val compressed = compressBitmap(frame, quality = 70)
            if (compressed != null) {
                uploadAlert(compressed)
            }
        }
    }

    /**
     * 带文字描述触发告警
     */
    fun trigger(frame: Bitmap, message: String) {
        scope.launch {
            val compressed = compressBitmap(frame, quality = 70)
            if (compressed != null) {
                uploadAlertWithMessage(compressed, message)
            }
        }
    }

    /**
     * 刷新待重试的本地告警队列
     */
    fun flushPendingAlerts() {
        if (pendingAlerts.isEmpty() || isUploading) return
        scope.launch {
            isUploading = true
            val batch = pendingAlerts.toList()
            pendingAlerts.clear()
            batch.forEach { alert ->
                try {
                    uploadAlertBytes(alert.imageBytes, alert.message)
                } catch (e: Exception) {
                    pendingAlerts.add(alert)
                }
            }
            isUploading = false
        }
    }

    private suspend fun uploadAlert(imageData: ByteArray) {
        uploadAlertBytes(imageData, "Motion detected")
    }

    private suspend fun uploadAlertWithMessage(imageData: ByteArray, message: String) {
        uploadAlertBytes(imageData, message)
    }

    private suspend fun uploadAlertBytes(imageData: ByteArray, message: String) {
        return withContext(Dispatchers.IO) {
            try {
                val json = JSONObject().apply {
                    put("deviceId", deviceId)
                    put("message", message)
                    put("timestamp", System.currentTimeMillis())
                    put("imageBase64", android.util.Base64.encodeToString(imageData, android.util.Base64.NO_WRAP))
                }

                val requestBody = json.toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("$signalingServerUrl/device/alert/trigger")
                    .post(requestBody)
                    .build()

                val response = client.newCall(request).execute()
                if (!response.isSuccessful) {
                    // 失败时加入重试队列
                    if (pendingAlerts.size < maxPendingAlerts) {
                        pendingAlerts.add(PendingAlert(imageData, message))
                    }
                }
                response.close()
            } catch (e: IOException) {
                // 网络异常，暂存本地
                if (pendingAlerts.size < maxPendingAlerts) {
                    pendingAlerts.add(PendingAlert(imageData, message))
                }
            }
        }
    }

    /**
     * 压缩 Bitmap 为 JPEG 字节数组
     */
    private fun compressBitmap(bitmap: Bitmap, quality: Int = 70): ByteArray? {
        return try {
            val stream = ByteArrayOutputStream()
            // 缩放到 640px 宽以保证传输效率
            val scaledWidth = 640
            val scaledHeight = (bitmap.height.toFloat() / bitmap.width * scaledWidth).toInt()
            val scaled = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true)
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            scaled.recycle()
            stream.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 释放资源
     */
    fun dispose() {
        scope.cancel()
        client.dispatcher.executorService.shutdown()
        pendingAlerts.clear()
    }

    /**
     * 待重试告警数据
     */
    private data class PendingAlert(
        val imageBytes: ByteArray,
        val message: String
    )
}
