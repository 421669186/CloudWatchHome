package com.cloudwatchhome.viewer.device

import com.cloudwatchhome.signaling.SignalingClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class DeviceInfo(
    val deviceId: String,
    val name: String,
    val isOnline: Boolean,
    val lastHeartbeat: Long
)

class DeviceManager(private val signalingClient: SignalingClient) {

    fun getPairedDevices(): Flow<List<DeviceInfo>> = flow {
        signalingClient.sendMessage("list_devices", emptyMap())
        // 实际实现需要监听信令返回
        emit(emptyList())
    }

    fun pairDevice(qrData: String): Flow<Boolean> = flow {
        val parts = qrData.split(":")
        if (parts.size == 2) {
            val deviceId = parts[0]
            val secret = parts[1]
            signalingClient.sendMessage("pair", mapOf("deviceId" to deviceId, "secret" to secret))
            emit(true)
        } else {
            emit(false)
        }
    }
}
