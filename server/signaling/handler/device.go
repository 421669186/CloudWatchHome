package handler

import (
    "context"
    "time"
    "github.com/gofiber/fiber/v2"
    "github.com/go-redis/redis/v8"
)

var rdb *redis.Client
var ctx = context.Background()

func init() {
    rdb = redis.NewClient(&redis.Options{
        Addr: "localhost:6379",
    })
}

type DeviceRegisterRequest struct {
    Secret string `json:"secret"`
}

func RegisterDevice(c *fiber.Ctx) error {
    var req DeviceRegisterRequest
    if err := c.BodyParser(&req); err != nil {
        return c.Status(400).JSON(fiber.Map{"error": "invalid request"})
    }

    deviceID := generateDeviceID()
    rdb.HSet(ctx, "device:"+deviceID, "secret", req.Secret, "registered_at", time.Now().Unix())

    return c.JSON(fiber.Map{"deviceId": deviceID, "secret": req.Secret})
}

func PairDevice(c *fiber.Ctx) error {
    return c.JSON(fiber.Map{"status": "paired"})
}

func ListDevices(c *fiber.Ctx) error {
    return c.JSON(fiber.Map{"devices": []string{}})
}

func Heartbeat(c *fiber.Ctx) error {
    return c.JSON(fiber.Map{"status": "ok"})
}

func TriggerAlert(c *fiber.Ctx) error {
    return c.JSON(fiber.Map{"status": "alert_triggered"})
}

func generateDeviceID() string {
    return time.Now().Format("20060102-150405")
}
