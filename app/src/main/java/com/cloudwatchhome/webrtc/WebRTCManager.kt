package com.cloudwatchhome.webrtc

import android.content.Context
import kotlinx.coroutines.*
import org.webrtc.*

/**
 * WebRTC 连接管理器 — 共享模块
 *
 * 采集端: 创建 PeerConnection，添加本地视频/音频轨，生成 offer 发送给观看端
 * 观看端: 创建 PeerConnection，接收 remote offer，生成 answer，渲染远端流
 *
 * 使用方式:
 * ```
 * // 初始化
 * WebRTCManager.init(context)
 *
 * // 采集端
 * val manager = WebRTCManager(
 *     role = WebRTCRole.CAMERA,
 *     signalingListener = signalingAdapter
 * )
 * manager.startCapture(localRenderer) // 采集端开始采集
 *
 * // 观看端
 * val manager = WebRTCManager(
 *     role = WebRTCRole.VIEWER,
 *     signalingListener = signalingAdapter
 * )
 * manager.setRemoteRenderer(remoteRenderer) // 设置远端渲染目标
 * ```
 */
class WebRTCManager(
    private val role: WebRTCRole,
    private val signalingListener: WebRTCSignalingListener,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + Job())
) {
    private var peerConnection: PeerConnection? = null
    private var localVideoTrack: VideoTrack? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var audioSource: AudioSource? = null
    private var videoCapturer: VideoCapturer? = null

    // ICE 服务器配置（STUN/TURN）
    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
    )

    companion object {
        private var isInitialized = false
        var peerConnectionFactory: PeerConnectionFactory? = null
            private set

        /**
         * 必须在 Application.onCreate 中调用一次
         */
        fun init(context: Context) {
            if (isInitialized) return
            val initializationOptions = PeerConnectionFactory.InitializationOptions.builder(context)
                .setFieldTrials("")
                .createInitializationOptions()
            PeerConnectionFactory.initialize(initializationOptions)

            val eglBase = EglBase.create()
            val options = PeerConnectionFactory.Options()

            peerConnectionFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
                .setOptions(options)
                .createPeerConnectionFactory()

            isInitialized = true
        }
    }

    /**
     * 创建 PeerConnection
     */
    fun createPeerConnection() {
        val factory = peerConnectionFactory
            ?: throw IllegalStateException("WebRTCManager.init() must be called first")

        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val observer = object : PeerConnection.Observer {
            override fun onIceCandidate(candidate: IceCandidate?) {
                candidate?.let { signalingListener.onSendIceCandidate(it) }
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}

            override fun onSignalingChange(state: PeerConnection.SignalingState?) {}

            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                when (state) {
                    PeerConnection.IceConnectionState.CONNECTED ->
                        signalingListener.onConnectionStateChange(WebRTCConnectionState.CONNECTED)
                    PeerConnection.IceConnectionState.DISCONNECTED ->
                        signalingListener.onConnectionStateChange(WebRTCConnectionState.DISCONNECTED)
                    PeerConnection.IceConnectionState.FAILED ->
                        signalingListener.onConnectionStateChange(WebRTCConnectionState.FAILED)
                    PeerConnection.IceConnectionState.CLOSED ->
                        signalingListener.onConnectionStateChange(WebRTCConnectionState.CLOSED)
                    else -> {}
                }
            }

            override fun onIceConnectionReceivingChange(receiving: Boolean) {}

            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}

            override fun onAddStream(stream: MediaStream?) {}

            override fun onRemoveStream(stream: MediaStream?) {}

            override fun onDataChannel(channel: DataChannel?) {}

            override fun onRenegotiationNeeded() {}

            override fun onAddTrack(
                receiver: RtpReceiver?,
                streams: Array<out MediaStream>?
            ) {
                receiver?.track()?.let { track ->
                    if (track is VideoTrack) {
                        onRemoteVideoTrack?.invoke(track)
                    }
                }
            }
        }

        peerConnection = factory.createPeerConnection(rtcConfig, observer)
    }

    /**
     * 远端视频轨回调（观看端使用）
     */
    var onRemoteVideoTrack: ((VideoTrack) -> Unit)? = null

    /**
     * 采集端：开始采集摄像头，添加本地视频/音频轨，生成 offer
     */
    fun startCapture(localRenderer: SurfaceViewRenderer?) {
        if (role != WebRTCRole.CAMERA) return
        val factory = peerConnectionFactory ?: return
        val pc = peerConnection ?: return

        // 创建视频源和视频轨
        videoSource = factory.createVideoSource(false)
        videoCapturer = createVideoCapturer()
        videoCapturer?.let { capturer ->
            val videoTrack = factory.createVideoTrack("video_track", videoSource)
            pc.addTrack(videoTrack)
            localVideoTrack = videoTrack

            // 绑定到本地预览
            localRenderer?.let {
                capturer.initialize(
                    SurfaceTextureHelper.create("capture_thread", null),
                    it.context, videoSource.capturerObserver
                )
                capturer.startCapture(640, 480, 30)
            }
        }

        // 创建音频源和音频轨
        val audioConstraints = MediaConstraints()
        audioSource = factory.createAudioSource(audioConstraints)
        localAudioTrack = factory.createAudioTrack("audio_track", audioSource)
        pc.addTrack(localAudioTrack)

        // 生成 offer
        createOffer()
    }

    /**
     * 创建 SDP offer（采集端）
     */
    private fun createOffer() {
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "false"))
        }

        pc.createOffer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                sdp?.let {
                    pc.setLocalDescription(this@SdpObserverAdapter, it)
                    signalingListener.onSendSdp(it)
                }
            }

            override fun onCreateFailure(error: String?) {
                signalingListener.onError("Failed to create offer: $error")
            }
        }, constraints)
    }

    /**
     * 观看端：创建 answer 回应远端 offer
     */
    fun createAnswer() {
        if (role != WebRTCRole.VIEWER) return
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        }

        pc.createAnswer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                sdp?.let {
                    pc.setLocalDescription(this@SdpObserverAdapter, it)
                    signalingListener.onSendSdp(it)
                }
            }

            override fun onCreateFailure(error: String?) {
                signalingListener.onError("Failed to create answer: $error")
            }
        }, constraints)
    }

    /**
     * 设置远端 SDP（offer 或 answer）
     */
    fun setRemoteSdp(type: SessionDescription.Type, sdpString: String) {
        val pc = peerConnection ?: return
        val sdp = SessionDescription(type, sdpString)
        pc.setRemoteDescription(object : SdpObserverAdapter() {
            override fun onSetSuccess() {
                // 如果收到的是 offer（观看端），自动生成 answer
                if (type == SessionDescription.Type.OFFER && role == WebRTCRole.VIEWER) {
                    createAnswer()
                }
            }

            override fun onSetFailure(error: String?) {
                signalingListener.onError("Failed to set remote SDP: $error")
            }
        }, sdp)
    }

    /**
     * 添加远端 ICE candidate
     */
    fun addIceCandidate(sdpMid: String, sdpMLineIndex: Int, sdp: String) {
        val candidate = IceCandidate(sdpMid, sdpMLineIndex, sdp)
        peerConnection?.addIceCandidate(candidate)
    }

    /**
     * 设置远端视频渲染器（观看端）
     */
    fun setRemoteRenderer(renderer: SurfaceViewRenderer) {
        onRemoteVideoTrack = { videoTrack ->
            videoTrack.addSink(renderer)
        }
    }

    /**
     * 创建视频采集器（默认后置摄像头）
     */
    private fun createVideoCapturer(): VideoCapturer? {
        return Camera2Enumerator.getDeviceNames().firstOrNull { name ->
            Camera2Enumerator.isFrontFacing(name).not()
        }?.let { name ->
            Camera2Enumerator.createCapturer(name, null)
        } ?: Camera2Enumerator.getDeviceNames().firstOrNull()?.let { name ->
            Camera2Enumerator.createCapturer(name, null)
        }
    }

    /**
     * 清理资源
     */
    fun dispose() {
        scope.cancel()
        videoCapturer?.stopCapture()
        videoCapturer?.dispose()
        localVideoTrack?.dispose()
        localAudioTrack?.dispose()
        videoSource?.dispose()
        audioSource?.dispose()
        peerConnection?.close()
        peerConnection = null
    }
}

/**
 * 简化 SdpObserver 适配器
 */
open class SdpObserverAdapter : SdpObserver {
    override fun onCreateSuccess(p0: SessionDescription?) {}
    override fun onCreateFailure(p0: String?) {}
    override fun onSetSuccess() {}
    override fun onSetFailure(p0: String?) {}
}
