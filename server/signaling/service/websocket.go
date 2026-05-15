package service

import (
	"encoding/json"
	"log"
	"sync"

	"github.com/gorilla/websocket"
)

// WebSocketHub WebSocket 连接管理中心
// 每个设备/观看端一个连接，通过 room ID 进行消息路由
type WebSocketHub struct {
	mu      sync.RWMutex
	clients map[string]*websocket.Conn // clientID -> conn
}

// NewWebSocketHub 创建 WebSocket Hub
func NewWebSocketHub() *WebSocketHub {
	return &WebSocketHub{
		clients: make(map[string]*websocket.Conn),
	}
}

// Register 注册客户端连接
func (h *WebSocketHub) Register(clientID string, conn *websocket.Conn) {
	h.mu.Lock()
	defer h.mu.Unlock()

	// 如果已存在旧连接，先关闭
	if oldConn, exists := h.clients[clientID]; exists {
		oldConn.Close()
	}

	h.clients[clientID] = conn
	log.Printf("WebSocket client registered: %s (total: %d)", clientID, len(h.clients))
}

// Unregister 注销客户端连接
func (h *WebSocketHub) Unregister(clientID string) {
	h.mu.Lock()
	defer h.mu.Unlock()

	if conn, exists := h.clients[clientID]; exists {
		conn.Close()
		delete(h.clients, clientID)
		log.Printf("WebSocket client unregistered: %s (total: %d)", clientID, len(h.clients))
	}
}

// SendToClient 发送消息到指定客户端
func (h *WebSocketHub) SendToClient(clientID string, message interface{}) error {
	h.mu.RLock()
	conn, exists := h.clients[clientID]
	h.mu.RUnlock()

	if !exists {
		return nil // 客户端不在线，静默丢弃
	}

	data, err := json.Marshal(message)
	if err != nil {
		return err
	}

	return conn.WriteMessage(websocket.TextMessage, data)
}

// BroadcastToPair 向设备-观看端配对双方发送消息
// cameraID 发送消息给对应的 viewerID，反之亦然
func (h *WebSocketHub) BroadcastToPair(fromID, toID string, message interface{}) error {
	// 发送给目标
	if err := h.SendToClient(toID, message); err != nil {
		log.Printf("Failed to send to %s: %v", toID, err)
	}

	// 也发送给来源（回显确认）
	data, _ := json.Marshal(message)
	log.Printf("Signaling: %s -> %s: %s", fromID, toID, string(data))
	return nil
}

// GetConnectedCount 获取当前连接数
func (h *WebSocketHub) GetConnectedCount() int {
	h.mu.RLock()
	defer h.mu.RUnlock()
	return len(h.clients)
}

// IsConnected 检查客户端是否在线
func (h *WebSocketHub) IsConnected(clientID string) bool {
	h.mu.RLock()
	defer h.mu.RUnlock()
	_, exists := h.clients[clientID]
	return exists
}

// Close 关闭所有连接
func (h *WebSocketHub) Close() {
	h.mu.Lock()
	defer h.mu.Unlock()

	for clientID, conn := range h.clients {
		conn.Close()
		delete(h.clients, clientID)
	}
	log.Println("WebSocket hub closed")
}
