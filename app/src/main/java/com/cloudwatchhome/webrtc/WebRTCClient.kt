package com.cloudwatchhome.webrtc

/**
 * WebRTC 客户端门面 — 简化外部调用
 *
 * 委托给 WebRTCManager，提供更简洁的 API
 */
class WebRTCClient(
    private val role: WebRTCRole,
    private val signalingListener: WebRTCSignalingListener
) {
    private val manager = WebRTCManager(role, signalingListener)

    /** 创建 PeerConnection */
    fun createPeerConnection() = manager.createPeerConnection()

    /** 采集端：开始采集摄像头并生成 offer */
    fun startCapture(localRenderer: org.webrtc.SurfaceViewRenderer?) = manager.startCapture(localRenderer)

    /** 观看端：设置远端渲染目标 */
    fun setRemoteRenderer(renderer: org.webrtc.SurfaceViewRenderer) = manager.setRemoteRenderer(renderer)

    /** 设置远端 SDP */
    fun setRemoteSdp(type: org.webrtc.SessionDescription.Type, sdp: String) = manager.setRemoteSdp(type, sdp)

    /** 添加 ICE candidate */
    fun addIceCandidate(sdpMid: String, sdpMLineIndex: Int, sdp: String) = manager.addIceCandidate(sdpMid, sdpMLineIndex, sdp)

    /** 释放资源 */
    fun dispose() = manager.dispose()

    companion object {
        /** 初始化 WebRTC（Application.onCreate 调用一次） */
        fun init(context: android.content.Context) = WebRTCManager.init(context)
    }
}
