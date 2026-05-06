package handler

import (
	"fmt"

	"github.com/gofiber/fiber/v2"
)

type RegisterTokenRequest struct {
	Token    string `json:"token"`
	DeviceID string `json:"deviceId"`
}

type AlertRequest struct {
	DeviceID string `json:"deviceId"`
	Message  string `json:"message"`
	ImageURL string `json:"imageUrl,omitempty"`
}

func RegisterToken(c *fiber.Ctx) error {
	var req RegisterTokenRequest
	if err := c.BodyParser(&req); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": "invalid request"})
	}

	// 存储 Token 到 Redis（简化版）
	fmt.Printf("Registered token for device %s\n", req.DeviceID)
	return c.JSON(fiber.Map{"status": "registered"})
}

func SendAlert(c *fiber.Ctx) error {
	var req AlertRequest
	if err := c.BodyParser(&req); err != nil {
		return c.Status(400).JSON(fiber.Map{"error": "invalid request"})
	}

	// 调用 FCM 发送推送（需要 FCM Server Key）
	fmt.Printf("Sending alert to device %s: %s\n", req.DeviceID, req.Message)
	return c.JSON(fiber.Map{"status": "sent"})
}
