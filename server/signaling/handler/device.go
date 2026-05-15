package handler

import (
	"github.com/gofiber/fiber/v2"
	"github.com/cloudwatchhome/signaling/service"
)

var (
	DeviceService *service.DeviceService
	WSHub         *service.WebSocketHub
)

// RegisterDeviceRequest 设备注册请求
type RegisterDeviceRequest struct {
	// 可选的客户端标识（设备型号等）
	ClientInfo map[string]string `json:"clientInfo,omitempty"`
}

// PairDeviceRequest 设备配对请求
type PairDeviceRequest struct {
	DeviceID string `json:"deviceId"`
	Secret   string `json:"secret"`
	ViewerID string `json:"viewerId"`
}

// HeartbeatRequest 心跳请求
type HeartbeatRequest struct {
	DeviceID  string `json:"deviceId"`
	Timestamp int64  `json:"timestamp"`
}

// AlertTriggerRequest 告警触发请求
type AlertTriggerRequest struct {
	DeviceID  string `json:"deviceId"`
	Message   string `json:"message"`
	ImageURL  string `json:"imageUrl,omitempty"`
	Timestamp int64  `json:"timestamp"`
}

// RegisterDevice 注册设备
// POST /device/register
func RegisterDevice(c *fiber.Ctx) error {
	deviceID, secret, err := DeviceService.RegisterDevice()
	if err != nil {
		return c.Status(500).JSON(fiber.Map{"error": err.Error()})
	}

	return c.JSON(fiber.Map{
		"deviceId": deviceID,
		"secret":   secret,
	})
}

// PairDevice 配对设备
// POST /device/pair
func PairDevice(c *fiber.Ctx) error {
	var req PairDeviceRequest
	if err := c.BodyParser(&req); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": "invalid request body"})
	}

	if req.DeviceID == "" || req.Secret == "" {
		return c.Status(400).JSON(fiber.Map{"error": "deviceId and secret are required"})
	}

	// viewerID 可选，默认为请求方标识
	viewerID := req.ViewerID
	if viewerID == "" {
		viewerID = c.IP() // 简单用 IP 作为 viewerID（实际应用中使用用户 ID）
	}

	if err := DeviceService.PairDevice(req.DeviceID, req.Secret, viewerID); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": err.Error()})
	}

	// 通知采集端配对成功
	WSHub.SendToClient(req.DeviceID, fiber.Map{
		"type":    "paired",
		"message": "Device paired successfully",
	})

	return c.JSON(fiber.Map{
		"status":   "paired",
		"deviceId": req.DeviceID,
	})
}

// ListDevices 获取已配对设备列表
// GET /device/list?viewerId=xxx
func ListDevices(c *fiber.Ctx) error {
	viewerID := c.Query("viewerId")
	if viewerID == "" {
		viewerID = c.IP()
	}

	devices, err := DeviceService.GetPairedDevices(viewerID)
	if err != nil {
		return c.Status(500).JSON(fiber.Map{"error": err.Error()})
	}

	return c.JSON(fiber.Map{
		"devices": devices,
	})
}

// Heartbeat 心跳上报
// POST /device/heartbeat
func Heartbeat(c *fiber.Ctx) error {
	var req HeartbeatRequest
	if err := c.BodyParser(&req); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": "invalid request body"})
	}

	if req.DeviceID == "" {
		return c.Status(400).JSON(fiber.Map{"error": "deviceId is required"})
	}

	if err := DeviceService.UpdateHeartbeat(req.DeviceID); err != nil {
		return c.Status(500).JSON(fiber.Map{"error": err.Error()})
	}

	return c.JSON(fiber.Map{"status": "ok"})
}

// TriggerAlert 触发告警
// POST /device/alert/trigger
func TriggerAlert(c *fiber.Ctx) error {
	var req AlertTriggerRequest
	if err := c.BodyParser(&req); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": "invalid request body"})
	}

	if req.DeviceID == "" {
		return c.Status(400).JSON(fiber.Map{"error": "deviceId is required"})
	}

	// 记录告警
	if err := DeviceService.TriggerAlert(req.DeviceID, req.Message, req.Timestamp); err != nil {
		return c.Status(500).JSON(fiber.Map{"error": err.Error()})
	}

	// 通知所有配对的观看端
	viewers, _ := DeviceService.GetDeviceViewers(req.DeviceID)
	for _, viewerID := range viewers {
		WSHub.SendToClient(viewerID, fiber.Map{
			"type":      "alert",
			"deviceId":  req.DeviceID,
			"message":   req.Message,
			"imageUrl":  req.ImageURL,
			"timestamp": req.Timestamp,
		})
	}

	return c.JSON(fiber.Map{"status": "alert_triggered"})
}
