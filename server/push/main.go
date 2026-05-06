package main

import (
	"log"

	"github.com/gofiber/fiber/v2"
	"github.com/cloudwatchhome/push/handler"
)

func main() {
	app := fiber.New()

	api := app.Group("/push")
	api.Post("/alert", handler.SendAlert)
	api.Post("/register", handler.RegisterToken)

	log.Println("Push server starting on :8081")
	log.Fatal(app.Listen(":8081"))
}
