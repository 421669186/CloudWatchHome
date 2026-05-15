package main

import (
	"log"
	"os"

	"github.com/go-redis/redis/v8"
	"github.com/gofiber/fiber/v2"
	"github.com/cloudwatchhome/signaling/handler"
	"github.com/cloudwatchhome/signaling/service"
)

func main() {
	// Redis 连接
	redisAddr := os.Getenv("REDIS_ADDR")
	if redisAddr == "" {
		redisAddr = "localhost:6379"
	}

	rdb := redis.NewClient(&redis.Options{
		Addr: redisAddr,
	})

	// 初始化服务
	handler.DeviceService = service.NewDeviceService(rdb)
	handler.WSHub = service.NewWebSocketHub()

	app := fiber.New(fiber.Config{
		ErrorHandler: func(c *fiber.Ctx, err error) error {
			return c.Status(500).JSON(fiber.Map{"error": err.Error()})
		},
	})

	// REST API 路由
	api := app.Group("/device")
	api.Post("/register", handler.RegisterDevice)
	api.Post("/pair", handler.PairDevice)
	api.Get("/list", handler.ListDevices)
	api.Post("/heartbeat", handler.Heartbeat)
	api.Post("/alert/trigger", handler.TriggerAlert)

	// WebSocket 信令
	app.Get("/ws/signal", handler.WebSocketSignal)

	log.Println("Signaling server starting on :8080")
	log.Fatal(app.Listen(":8080"))
}
