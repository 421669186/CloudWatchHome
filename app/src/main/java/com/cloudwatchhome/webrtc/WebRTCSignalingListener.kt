package com.cloudwatchhome.webrtc

/**
 * WebRTC 角色：采集端 或 观看端
 */
enum class WebRTCRole {
    CAMERA,   // 采集端：创建 offer，发送视频流
    VIEWER    // 观看端：接收 offer，渲染视频流
}

/**
 * 信令回调接口 — WebRTCManager 通过它发送 SDP/ICE 到远端
 */
interface WebRTCSignalingListener {
    /** 发送 SDP（offer 或 answer）到信令服务器 */
    fun onSendSdp(sdp: org.webrtc.SessionDescription)

    /** 发送 ICE candidate 到信令服务器 */
    fun onSendIceCandidate(candidate: org.webrtc.IceCandidate)

    /** 连接状态变化 */
    fun onConnectionStateChange(state: WebRTCConnectionState)

    /** 错误回调 */
    fun onError(error: String)
}

/**
 * WebRTC 连接状态
 */
enum class WebRTCConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    FAILED,
    CLOSED
}
