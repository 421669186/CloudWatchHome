package handler

import (
    "fmt"
    "net/http"

    "github.com/gofiber/fiber/v2"
    "github.com/gorilla/websocket"
)

var upgrader = websocket.Upgrader{
    CheckOrigin: func(r *http.Request) bool { return true },
}

func WebSocketSignal(c *fiber.Ctx) error {
    ws, err := upgrader.Upgrade(c.Context().ResponseWriter(), c.Context().Request(), nil)
    if err != nil {
        return err
    }
    defer ws.Close()

    for {
        _, msg, err := ws.ReadMessage()
        if err != nil {
            break
        }
        fmt.Printf("Received: %s\n", msg)
        // 处理信令消息
    }
    return nil
}
