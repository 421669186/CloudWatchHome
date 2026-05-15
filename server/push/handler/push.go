package handler

import (
	"log"

	"github.com/gofiber/fiber/v2"
)

// RegisterTokenRequest FCM Token 注册请求
type RegisterTokenRequest struct {
	Token    string `json:"token"`
	DeviceID string `json:"deviceId"`
}

// AlertRequest 告警推送请求
type AlertRequest struct {
	DeviceID string `json:"deviceId"`
	Message  string `json:"message"`
	ImageURL string `json:"imageUrl,omitempty"`
}

// RegisterToken 注册观看端 FCM Token
// POST /push/register
func RegisterToken(c *fiber.Ctx) error {
	var req RegisterTokenRequest
	if err := c.BodyParser(&req); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": "invalid request"})
	}

	if req.Token == "" || req.DeviceID == "" {
		return c.Status(400).JSON(fiber.Map{"error": "token and deviceId are required"})
	}

	// TODO: 存储 Token 到 Redis，关联 viewerID
	// rdb.HSet(ctx, "fcm:"+req.DeviceID, "token", req.Token)
	log.Printf("Registered FCM token for device %s: %s", req.DeviceID, req.Token)

	return c.JSON(fiber.Map{
		"status":   "registered",
		"deviceId": req.DeviceID,
	})
}

// SendAlert 发送告警推送通知
// POST /push/alert
func SendAlert(c *fiber.Ctx) error {
	var req AlertRequest
	if err := c.BodyParser(&req); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": "invalid request"})
	}

	if req.DeviceID == "" {
		return c.Status(400).JSON(fiber.Map{"error": "deviceId is required"})
	}

	// TODO: 从 Redis 获取 FCM Token，调用 Firebase Admin SDK 发送推送
	// token := getFCMToken(req.DeviceID)
	// sendFCMMessage(token, req.Message, req.ImageURL)
	log.Printf("Sending alert to device %s: %s (image: %s)", req.DeviceID, req.Message, req.ImageURL)

	return c.JSON(fiber.Map{
		"status":   "sent",
		"deviceId": req.DeviceID,
	})
}
