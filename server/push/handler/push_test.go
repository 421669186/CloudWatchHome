package handler

import (
	"testing"
)

func TestRegisterTokenRequest(t *testing.T) {
	req := RegisterTokenRequest{
		Token:    "test-token",
		DeviceID: "test-device",
	}
	if req.Token != "test-token" {
		t.Errorf("Expected token 'test-token', got '%s'", req.Token)
	}
	if req.DeviceID != "test-device" {
		t.Errorf("Expected device ID 'test-device', got '%s'", req.DeviceID)
	}
}

func TestAlertRequest(t *testing.T) {
	req := AlertRequest{
		DeviceID: "test-device",
		Message:  "Motion detected",
		ImageURL: "http://example.com/image.jpg",
	}
	if req.DeviceID != "test-device" {
		t.Errorf("Expected device ID 'test-device', got '%s'", req.DeviceID)
	}
	if req.Message != "Motion detected" {
		t.Errorf("Expected message 'Motion detected', got '%s'", req.Message)
	}
	if req.ImageURL != "http://example.com/image.jpg" {
		t.Errorf("Expected image URL, got '%s'", req.ImageURL)
	}
}
