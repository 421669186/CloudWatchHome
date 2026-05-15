package handler

import (
	"encoding/json"
	"log"
	"net/http"

	"github.com/gofiber/fiber/v2"
	"github.com/gorilla/websocket"
	"github.com/cloudwatchhome/signaling/model"
)

var upgrader = websocket.Upgrader{
	CheckOrigin: func(r *http.Request) bool { return true },
}

// WebSocketSignal WebSocket 信令端点
// GET /ws/signal?clientId=xxx&role=camera|viewer
func WebSocketSignal(c *fiber.Ctx) error {
	clientID := c.Query("clientId")
	role := c.Query("role") // "camera" or "viewer"

	if clientID == "" {
		return c.Status(400).JSON(fiber.Map{"error": "clientId is required"})
	}

	// 升级 HTTP 到 WebSocket
	ws, err := upgrader.Upgrade(c.Context().ResponseWriter(), c.Context().Request(), nil)
	if err != nil {
		log.Printf("WebSocket upgrade failed: %v", err)
		return err
	}
	defer func() {
		ws.Close()
		WSHub.Unregister(clientID)
	}()

	// 注册到 Hub
	WSHub.Register(clientID, ws)
	log.Printf("WebSocket connected: clientId=%s, role=%s", clientID, role)

	// 发送连接确认
	WSHub.SendToClient(clientID, fiber.Map{
		"type":    "connected",
		"message": "Signaling connection established",
	})

	// 消息循环
	for {
		_, msgBytes, err := ws.ReadMessage()
		if err != nil {
			if websocket.IsUnexpectedCloseError(err, websocket.CloseGoingAway, websocket.CloseNormalClosure) {
				log.Printf("WebSocket error for %s: %v", clientID, err)
			}
			break
		}

		var msg model.SignalingMessage
		if err := json.Unmarshal(msgBytes, &msg); err != nil {
			log.Printf("Invalid message from %s: %v", clientID, err)
			continue
		}

		handleSignalingMessage(clientID, role, msg)
	}

	return nil
}

// handleSignalingMessage 处理信令消息
func handleSignalingMessage(clientID, role string, msg model.SignalingMessage) {
	switch msg.Type {
	case "offer":
		// 采集端 -> 信令服务器 -> 观看端
		// msg.Payload["targetViewerId"] 指定目标观看端
		targetID := getStringFromPayload(msg.Payload, "targetViewerId")
		if targetID == "" {
			targetID = getStringFromPayload(msg.Payload, "targetId")
		}
		if targetID != "" {
			forwarded := model.SignalingMessage{
				Type:    "offer",
				SDP:     msg.SDP,
				SDPType: msg.SDPType,
			}
			WSHub.BroadcastToPair(clientID, targetID, forwarded)
		}

	case "answer":
		// 观看端 -> 信令服务器 -> 采集端
		targetID := getStringFromPayload(msg.Payload, "targetCameraId")
		if targetID == "" {
			targetID = getStringFromPayload(msg.Payload, "targetId")
		}
		if targetID != "" {
			forwarded := model.SignalingMessage{
				Type:    "answer",
				SDP:     msg.SDP,
				SDPType: msg.SDPType,
			}
			WSHub.BroadcastToPair(clientID, targetID, forwarded)
		}

	case "ice-candidate":
		// 双向转发 ICE candidate
		targetID := getStringFromPayload(msg.Payload, "targetId")
		if targetID != "" {
			forwarded := model.SignalingMessage{
				Type:          "ice-candidate",
				SDPMid:        msg.SDPMid,
				SDPMLineIndex: msg.SDPMLineIndex,
				Candidate:     msg.Candidate,
			}
			WSHub.BroadcastToPair(clientID, targetID, forwarded)
		}

	case "pair":
		// 观看端配对请求（通过 WebSocket 也可配对）
		deviceID := getStringFromPayload(msg.Payload, "deviceId")
		secret := getStringFromPayload(msg.Payload, "secret")
		if deviceID != "" && secret != "" {
			err := DeviceService.PairDevice(deviceID, secret, clientID)
			if err != nil {
				WSHub.SendToClient(clientID, fiber.Map{
					"type":  "pair_error",
					"error": err.Error(),
				})
			} else {
				WSHub.SendToClient(clientID, fiber.Map{
					"type":     "paired",
					"deviceId": deviceID,
				})
				WSHub.SendToClient(deviceID, fiber.Map{
					"type":    "paired",
					"viewerId": clientID,
				})
			}
		}

	case "list_devices":
		// 查询已配对设备
		devices, err := DeviceService.GetPairedDevices(clientID)
		if err != nil {
			WSHub.SendToClient(clientID, fiber.Map{
				"type":  "device_list_error",
				"error": err.Error(),
			})
		} else {
			WSHub.SendToClient(clientID, fiber.Map{
				"type":    "device_list",
				"devices": devices,
			})
		}

	default:
		log.Printf("Unknown message type from %s: %s", clientID, msg.Type)
	}
}

func getStringFromPayload(payload map[string]interface{}, key string) string {
	if payload == nil {
		return ""
	}
	if val, ok := payload[key]; ok {
		if str, ok := val.(string); ok {
			return str
		}
	}
	return ""
}
