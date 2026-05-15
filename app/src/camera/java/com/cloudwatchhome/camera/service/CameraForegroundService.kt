package com.cloudwatchhome.camera.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.cloudwatchhome.camera.CameraActivity

/**
 * 采集端前台服务 — 后台保活
 *
 * 职责：
 * - 以前台服务方式运行 Camera + 运动检测 + WebRTC 连接
 * - 通过持久通知防止系统杀死进程
 * - 维护心跳与信令服务器的连接
 *
 * 在 Android 8.0+ 上，后台运行的前台服务是保持采集持续工作的必要条件。
 */
class CameraForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "camera_foreground_service"
        const val CHANNEL_NAME = "CloudWatchHome 采集服务"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.cloudwatchhome.camera.STOP_SERVICE"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val notification = buildNotification()
        startForeground(NOTIFICATION_ID, notification)

        // 后续在此启动:
        // - 信令客户端连接
        // - 心跳定时器
        // - 摄像头采集
        // - 运动检测
        // - WebRTC 连接管理

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        // 清理资源: 停止摄像头、关闭 WebRTC、断开信令
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持采集服务在后台运行"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, CameraActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, CameraForegroundService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CloudWatchHome 监控中")
            .setContentText("摄像头正在采集，运动检测已开启")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "停止", stopIntent)
            .build()
    }
}
