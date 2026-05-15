package model

import "time"

// Device 设备信息
type Device struct {
	DeviceID     string    `json:"deviceId"`
	Secret       string    `json:"secret,omitempty"`
	RegisteredAt time.Time `json:"registeredAt"`
}

// DevicePairing 配对关系
type DevicePairing struct {
	DeviceID  string `json:"deviceId"`
	ViewerID  string `json:"viewerId"`
	PairedAt  int64  `json:"pairedAt"`
}

// AlertEvent 告警事件
type AlertEvent struct {
	DeviceID  string `json:"deviceId"`
	Message   string `json:"message"`
	Timestamp int64  `json:"timestamp"`
	ImageURL  string `json:"imageUrl,omitempty"`
}

// SignalingMessage WebSocket 信令消息
type SignalingMessage struct {
	Type    string                 `json:"type"`
	Payload map[string]interface{} `json:"payload,omitempty"`
	// WebRTC specific
	SDP          string `json:"sdp,omitempty"`
	SDPType      string `json:"sdpType,omitempty"`
	SDPMid       string `json:"sdpMid,omitempty"`
	SDPMLineIndex int    `json:"sdpMLineIndex,omitempty"`
	Candidate    string `json:"candidate,omitempty"`
}

// DeviceStatus 设备在线状态
type DeviceStatus struct {
	DeviceID      string `json:"deviceId"`
	IsOnline      bool   `json:"isOnline"`
	LastHeartbeat int64  `json:"lastHeartbeat"`
}
