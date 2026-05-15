package service

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"fmt"
	"time"

	"github.com/go-redis/redis/v8"
)

var ctx = context.Background()

const (
	deviceKeyPrefix  = "device:"
	pairingKeyPrefix = "pairing:"
	onlineKeyPrefix  = "online:"
	heartbeatTimeout = 90 * time.Second
)

// DeviceService 设备管理服务
type DeviceService struct {
	rdb *redis.Client
}

// NewDeviceService 创建设备服务
func NewDeviceService(rdb *redis.Client) *DeviceService {
	return &DeviceService{rdb: rdb}
}

// RegisterDevice 注册设备，返回设备 ID 和密钥
func (s *DeviceService) RegisterDevice() (deviceID string, secret string, err error) {
	deviceID = generateUUID()
	secret = generateSecret()

	key := deviceKeyPrefix + deviceID
	err = s.rdb.HSet(ctx, key,
		"secret", secret,
		"registered_at", time.Now().Unix(),
	).Err()
	if err != nil {
		return "", "", fmt.Errorf("failed to register device: %w", err)
	}

	return deviceID, secret, nil
}

// GetDevice 获取设备信息
func (s *DeviceService) GetDevice(deviceID string) (map[string]string, error) {
	return s.rdb.HGetAll(ctx, deviceKeyPrefix+deviceID).Result()
}

// PairDevice 配对设备
func (s *DeviceService) PairDevice(deviceID, secret, viewerID string) error {
	// 验证设备是否存在且密钥匹配
	device, err := s.GetDevice(deviceID)
	if err != nil || len(device) == 0 {
		return fmt.Errorf("device not found")
	}
	if device["secret"] != secret {
		return fmt.Errorf("invalid secret")
	}

	// 存储配对关系
	key := pairingKeyPrefix + viewerID
	err = s.rdb.SAdd(ctx, key, deviceID).Err()
	if err != nil {
		return fmt.Errorf("failed to pair device: %w", err)
	}

	return nil
}

// GetPairedDevices 获取观看端已配对的设备列表
func (s *DeviceService) GetPairedDevices(viewerID string) ([]map[string]interface{}, error) {
	deviceIDs, err := s.rdb.SMembers(ctx, pairingKeyPrefix+viewerID).Result()
	if err != nil {
		return nil, err
	}

	var devices []map[string]interface{}
	for _, id := range deviceIDs {
		online := s.IsDeviceOnline(id)
		lastHB, _ := s.rdb.Get(ctx, onlineKeyPrefix+id).Int64()

		devices = append(devices, map[string]interface{}{
			"deviceId":      id,
			"isOnline":      online,
			"lastHeartbeat": lastHB,
		})
	}

	return devices, nil
}

// UpdateHeartbeat 更新设备心跳
func (s *DeviceService) UpdateHeartbeat(deviceID string) error {
	return s.rdb.SetEX(ctx, onlineKeyPrefix+deviceID, time.Now().Unix(), heartbeatTimeout).Err()
}

// IsDeviceOnline 检查设备是否在线
func (s *DeviceService) IsDeviceOnline(deviceID string) bool {
	exists, _ := s.rdb.Exists(ctx, onlineKeyPrefix+deviceID).Result()
	return exists > 0
}

// TriggerAlert 记录告警事件
func (s *DeviceService) TriggerAlert(deviceID, message string, timestamp int64) error {
	key := fmt.Sprintf("alert:%s:%d", deviceID, timestamp)
	return s.rdb.HSet(ctx, key,
		"device_id", deviceID,
		"message", message,
		"timestamp", timestamp,
	).Err()
}

// GetDeviceViewers 获取设备关联的所有观看端
func (s *DeviceService) GetDeviceViewers(deviceID string) ([]string, error) {
	// 扫描所有 pairing: 键，找到包含此设备的观看端
	var viewers []string
	iter := s.rdb.Scan(ctx, 0, pairingKeyPrefix+"*", 0).Iterator()
	for iter.Next(ctx) {
		viewerKey := iter.Val()
		isMember, _ := s.rdb.SIsMember(ctx, viewerKey, deviceID).Result()
		if isMember {
			// 提取 viewerID (去掉 "pairing:" 前缀)
			viewerID := viewerKey[len(pairingKeyPrefix):]
			viewers = append(viewers, viewerID)
		}
	}
	return viewers, nil
}

func generateUUID() string {
	b := make([]byte, 8)
	rand.Read(b)
	return hex.EncodeToString(b)
}

func generateSecret() string {
	b := make([]byte, 16)
	rand.Read(b)
	return hex.EncodeToString(b)
}
