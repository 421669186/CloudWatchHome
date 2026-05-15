# CloudWatchHome — AI 开发上下文（跨 IDE 通用）

> 最后更新: 2026-05-15 | 当前完成度: ~65%（代码可编译，功能链路待串联）

---

## 项目概述

CloudWatchHome（云看家）— 利用旧手机做家庭监控。同一 Gradle 工程通过 Product Flavors 编译两个 APK:
- **camera**: 采集端，装旧手机，负责摄像头采集 + 运动检测 + WebRTC 推流
- **viewer**: 观看端，装主力机，负责设备管理 + 实时播放 + 告警查看

## 架构层次

```
Android App (Kotlin)          后端服务 (Go)
├─ main/   共享模块            ├─ signaling  (8080)  设备注册/配对/心跳/WebRTC 信令
├─ camera/ 采集端专属          ├─ push       (8081)  FCM 推送
└─ viewer/ 观看端专属          ├─ redis              在线状态 + 配对关系
                               └─ coturn (3478)      STUN/TURN NAT 穿透
```

---

## 构建命令

```bash
# Android（需本机配好 Java 17 + Android SDK 34）
./gradlew assembleCameraDebug    # 采集端 APK
./gradlew assembleViewerDebug    # 观看端 APK
./gradlew testCameraDebugUnitTest  # Camera 端单元测试

# 后端
cd server && docker-compose up -d   # 启动全部服务
cd server/signaling && go test ./...  # 信令测试
cd server/push && go test ./...       # 推送测试
```

### 环境要求
| 依赖 | 版本 |
|------|------|
| Java (JAVA_HOME) | 17+ |
| Android SDK | API 34 + Build Tools 34.0.0 |
| Go | 1.22+ |
| Docker | 24+ |
| Redis | 7 (docker-compose 内) |

---

## 当前完成状态

### 已完成 ✅

| 模块 | 文件 | 说明 |
|------|------|------|
| **构建系统** | `build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts` | Product Flavors (camera/viewer), 14 个依赖, Hilt + kapt |
| **共享-App** | `CloudWatchHomeApp.kt` | `@HiltAndroidApp` 入口 |
| **共享-配置** | `config/AppConfig.kt` | DataStore 信令地址/设备ID 存储 |
| **共享-信令** | `signaling/SignalingClient.kt` | OkHttp WebSocket 信令客户端 |
| **共享-配对** | `pairing/QRPairingManager.kt` | ZXing 二维码生成/解析 |
| **共享-配对** | `pairing/QRScannerHelper.kt` | ActivityResultContract 扫码封装 |
| **共享-WebRTC** | `webrtc/WebRTCSignalingListener.kt` | 回调接口定义 |
| **共享-WebRTC** | `webrtc/WebRTCManager.kt` | PeerConnection 全周期管理 (300行) |
| **共享-WebRTC** | `webrtc/WebRTCClient.kt` | 门面类，简化外部调用 |
| **共享-网络** | `network/NetworkMonitor.kt` | ConnectivityManager Flow 监听 |
| **Camera-相机** | `camera/Camera2Wrapper.kt` | Camera2 打开/预览会话 Flow 封装 |
| **Camera-入口** | `CameraActivity.kt` | 骨架 Activity，仅创建 Camera2Wrapper |
| **Camera-编码** | `encoder/H264Encoder.kt` | MediaCodec H.264 硬编码，Surface 输入 |
| **Camera-运动** | `motion/MotionConfig.kt` | 灵敏度配置（高/中/低） |
| **Camera-运动** | `motion/FrameDiffDetector.kt` | 帧差法检测 |
| **Camera-运动** | `motion/MotionDetector.kt` | 协程检测循环（帧差→TFLite） |
| **Camera-运动** | `motion/TFLiteDetector.kt` | TFLite 人形确认 |
| **Camera-告警** | `alarm/AlarmTrigger.kt` | 截图压缩 + Base64 + HTTP 上报 |
| **Camera-服务** | `service/CameraForegroundService.kt` | 前台 Service + 通知栏 |
| **Camera-测试** | `motion/FrameDiffDetectorTest.kt` | 1 个单元测试 |
| **Viewer-入口** | `DeviceListActivity.kt` | 骨架 Activity |
| **Viewer-设备** | `device/DeviceManager.kt` | 设备配对/列表管理 |
| **Viewer-设备** | `device/DeviceAdapter.kt` | RecyclerView ListAdapter + DiffUtil |
| **Viewer-播放** | `player/VideoPlayerActivity.kt` | 空壳 Activity |
| **Viewer-告警** | `alert/AlertListActivity.kt` | 告警列表 Activity |
| **Viewer-告警** | `alert/AlertAdapter.kt` | RecyclerView 告警适配器 |
| **Viewer-分屏** | `grid/MultiDeviceGrid.kt` | 1/2/4 路自适应 GridLayout |
| **后端-信令** | `signaling/main.go` | Fiber 路由 + Redis 连接 + 依赖注入 |
| **后端-信令** | `signaling/model/device.go` | 数据结构定义 |
| **后端-信令** | `signaling/service/device.go` | Redis 设备服务（UUID 注册/配对/心跳/告警） |
| **后端-信令** | `signaling/service/websocket.go` | WebSocket Hub（注册/消息路由） |
| **后端-信令** | `signaling/handler/device.go` | 5 个 REST handler（完整实现） |
| **后端-信令** | `signaling/handler/signal.go` | WebSocket 信令路由（offer/answer/ICE/pair/list） |
| **后端-推送** | `push/main.go` | Fiber 路由 |
| **后端-推送** | `push/handler/push.go` | FCM Token 注册 + 推送（预留对接点） |
| **后端-推送** | `push/handler/push_test.go` | 数据结构单元测试 |
| **部署** | `docker-compose.yml` | signaling + push + redis + coturn |
| **部署** | `signaling/Dockerfile`, `push/Dockerfile` | 多阶段构建 |
| **资源** | Manifest (main/camera/viewer) | 权限 + Service/Activity 注册齐全 |
| **资源** | `proguard-rules.pro` | 混淆规则 |

### 待完成 ❌（按优先级）

| # | 模块 | 说明 | 预估难度 |
|---|------|------|----------|
| 1 | **CameraActivity 串联** | 把 Camera2Wrapper → MotionDetector → WebRTCManager → AlarmTrigger 的完整链路接起来。当前每个模块独立存在，但 Activity 里只 new 了一个 Camera2Wrapper 什么都没做 | 中 |
| 2 | **WebRTC ↔ SignalingClient 桥接** | SignalingClient 收到的信令消息需要转给 WebRTCManager；WebRTCManager 的 SDP/ICE 回调需要转给 SignalingClient 发送。需要写一个适配器/桥接类 | 中 |
| 3 | **DeviceListActivity 串联** | RecyclerView + SignalingClient + QRScanner + 跳转 VideoPlayer。当前骨架只 new 了 DeviceManager | 中 |
| 4 | **VideoPlayerActivity 实现** | WebRTC 渲染 + 播放控制 + 连接状态 UI | 中 |
| 5 | **Hilt DI 模块** | 创建 Module 类（`@Module @InstallIn`），统一注入 SignalingClient、WebRTCManager、DeviceService 等。当前各模块直接 new 对象 | 低 |
| 6 | **FCM SDK 接入** | push 服务的 `TODO` 标记点 → Firebase Admin SDK; Android 端 `FirebaseMessagingService` | 高（需 Firebase 项目） |
| 7 | **TFLite 模型** | `mobilenet_ssd.tflite` 放入 `camera/src/main/assets/` | 低（需下载模型） |
| 8 | **TURN 配置** | coturn `turnserver.conf` 补充 relay 凭证 | 低 |
| 9 | **PostgreSQL 持久化** | 当前仅 Redis，告警历史等需 PSQL（设计文档要求） | 中 |
| 10 | **整体联调** | 端到端：采集端注册 → 观看端配对 → WebRTC 连接 → 视频播放 → 运动告警 → FCM 推送 | 高 |

### 已知代码问题

- **`TFLiteDetector`**: `MotionDetector` 构造时传入 `context=null`，`loadModel()` 未被调用。运行时会 NPE
- **`FrameDiffDetector`**: 逐像素 `getPixel/setPixel`，实际跑起来很卡，生产需用 `RenderScript` 或 `ByteBuffer`
- **`AlarmTrigger`**: 告警截图 Base64 编码放进 JSON body——大图可能 OOM。生产建议先上传到对象存储再发 URL
- **`SignalingClient`**: 未实现断线重连，网络波动时 WebSocket 断开不会自动恢复

---

## 关键设计决策速查

- **同一代码库两 APK**: Product Flavor `camera` / `viewer`，非多模块
- **WebRTC 库**: `io.getstream:stream-webrtc-android:1.1.1`（Google 官方 WebRTC 的 Maven Central 分发）
- **信令协议**: JSON over WebSocket (`/ws/signal?clientId=xxx&role=camera|viewer`)
- **配对数据格式**: `deviceId::secret`（双冒号分隔）
- **Heartbeat TTL**: 90 秒 Redis key 过期
- **ICE 服务器**: 默认仅 Google STUN (`stun:stun.l.google.com:19302`)，生产需加 TURN
- **H264 编码**: MediaCodec COLOR_FormatSurface 模式，VBR 1500kbps
- **运动检测**: 帧差法（阈值 20/30/40）→ TFLite 二次确认（置信度 0.5/0.6/0.7）

---

## 下一步操作指引

### 如果你要接着开发（无论用哪个 AI IDE）

**第一优先级 — 让项目活起来:**
1. 检查 `CloudWatchHomeApp.kt` - 确认 Hilt 入口存在
2. 串 `CameraActivity` 最小链路: 打开相机 → 预览 → 帧差检测 → 信令注册 → WebSocket 连接
3. 启动 `docker-compose up -d`（依赖 Redis 的正常工作的信令服务）
4. 验证设备注册 API: `curl -X POST http://localhost:8080/device/register`

**第二优先级 — 双向视频:**
5. 实现 SignalingClient ↔ WebRTCManager 适配器
6. 完成 VideoPlayerActivity 渲染
7. 端到端测试 WebRTC 连接

**第三优先级 — 生产加固:**
8. Hilt DI 模块
9. FCM 接入
10. TURN 配置

### 如果你换了一个 AI IDE

打开项目后直接看这个文件（`AGENTS.md`），它包含所有你需要知道的上下文。关键文件索引:
- 设计文档: `docs/superpowers/specs/2026-05-06-cloudwatchhome-design.md`
- 实施计划: `docs/superpowers/plans/2026-05-06-cloudwatchhome-full-implementation.md`
- Android 构建: `app/build.gradle.kts`
- 后端入口: `server/signaling/main.go`, `server/push/main.go`
