package com.cloudwatchhome

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * CloudWatchHome Application 入口
 *
 * Hilt 依赖注入入口点，采集端和观看端共用。
 * 在 Application.onCreate 中初始化：
 * - WebRTC（PeerConnectionFactory）
 * - 信令客户端连接
 */
@HiltAndroidApp
class CloudWatchHomeApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // 初始化 WebRTC（全局一次）
        // WebRTCClient.init(this)

        // 后续在此初始化:
        // - 信令服务器连接
        // - 心跳定时器
        // - 网络状态监控
    }
}
