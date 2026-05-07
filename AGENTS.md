# AGENTS.md — CloudWatchHome 项目指南

本文件为 AI 编程助手（如 Claude Code、Cursor、GitHub Copilot）提供项目上下文、构建命令和代码规范。

---

## 项目概述

CloudWatchHome（云看家）是利用旧手机实现家庭监控的系统：
- **Android 应用**：通过 Gradle Product Flavors 编译出采集端（camera）和观看端（viewer）两个 APK
- **后端服务**：Go + Fiber 信令服务、推送服务，以及 coturn 中继服务
- **技术栈**：Kotlin (Android)、Go (后端)、WebRTC、TFLite、Redis、PostgreSQL

---

## 构建命令

### Android 应用

```bash
# 构建采集端 Debug 包
./gradlew assembleCameraDebug

# 构建观看端 Debug 包
./gradlew assembleViewerDebug

# 构建所有 flavor 的 Release 包
./gradlew assembleRelease

# 运行单元测试（所有模块）
./gradlew test

# 运行单个测试类
./gradlew test --tests "com.cloudwatchhome.webrtc.SignalingClientTest"

# 运行单个测试方法
./gradlew test --tests "com.cloudwatchhome.motion.MotionDetectorTest.detectMotion"

# 运行特定 flavor 的测试
./gradlew testCameraDebugUnitTest
./gradlew testViewerDebugUnitTest

# 代码检查（Lint）
./gradlew lint

# 指定 flavor 的 Lint
./gradlew lintCameraDebug
./gradlew lintViewerDebug

# 清理构建产物
./gradlew clean
```

### 后端服务（Go）

```bash
# 进入后端目录（假设在 server/ 下）
cd server/signaling && go build -o signaling main.go
cd server/push && go build -o push main.go

# 运行单个 Go 测试
go test ./signaling/... -v -run TestDeviceRegister
go test ./push/... -v -run TestFCMPush

# 运行所有后端测试
go test ./... -v

# Go 代码格式化
go fmt ./...

# Go 静态检查
go vet ./...

# 使用 golangci-lint（如果安装）
golangci-lint run
```

### Docker 服务

```bash
# 启动本地开发环境（coturn + 后端）
docker-compose up -d

# 查看日志
docker-compose logs -f signaling
```

---

## 代码风格规范

### Kotlin（Android）

- **命名约定**：
  - 类名：`PascalCase`（如 `MotionDetector`、`CameraActivity`）
  - 函数名：`camelCase`（如 `detectMotion()`、`startPreview()`）
  - 常量：`SCREAMING_SNAKE_CASE`（如 `const val MAX_RETRY_COUNT = 3`）
  - 变量：`camelCase`（如 `val deviceId = ""`）
  - 文件名与类名一致，使用 `.kt` 后缀

- **导入顺序**：
  - Android 标准库 → Kotlin 标准库 → 第三方库 → 项目内部包
  - 未使用的导入必须删除

- **协程使用**：
  - 使用 `viewModelScope` 或 `lifecycleScope` 管理生命周期
  - 后台任务使用 `Dispatchers.IO` 或 `Dispatchers.Default`
  - 避免 `GlobalScope`

- **空安全**：
  - 优先使用非空类型，必要时用 `?` 明确表示可空
  - 使用 `?:` 提供默认值，避免 `!!`
  - 使用 `let`、`takeIf` 等作用域函数处理可空对象

- **错误处理**：
  - 使用 `try-catch` 包裹可能抛异常的代码（Camera2、WebRTC）
  - 在采集端前台服务中捕获异常并记录，避免崩溃
  - 信令连接失败时实现指数退避重连

### Go（后端）

- **命名约定**：
  - 导出函数/类型：`PascalCase`（如 `func RegisterDevice()`）
  - 未导出函数/变量：`camelCase`（如 `func parseToken()`）
  - 常量：`camelCase` 或 `PascalCase`（根据是否导出）
  - 包名：全小写，简短（如 `signaling`、`push`）

- **错误处理**：
  - Go 显式处理错误：`if err != nil { return err }`
  - 使用 `fmt.Errorf("context: %w", err)` 包装错误链
  - 避免 `_` 忽略错误，除非明确不需要

- **目录结构**：
  - `main.go` 入口文件
  - `handler/` HTTP 处理器
  - `service/` 业务逻辑
  - `model/` 数据模型
  - `middleware/` 中间件（鉴权、日志等）

### 通用规范

- **提交信息**：使用中文或英文简洁描述，格式：`feat: 添加运动检测功能` 或 `fix: 修复 WebRTC 重连逻辑`
- **注释**：公共 API 和复杂逻辑必须添加注释，Kotlin 使用 `/** */`，Go 使用 `//`
- **魔法值**：避免硬编码，抽成常量或配置（如心跳间隔 30 秒、帧差阈值等）
- **配置管理**：后端配置从环境变量或 `config.yaml` 读取，Android 使用 DataStore

---

## 目录结构速查

```
app/src/
├── main/          # 两端共享代码（WebRTC、信令客户端、配对逻辑）
├── camera/        # 采集端专属（Camera2、编码、运动检测、前台服务）
└── viewer/       # 观看端专属（播放器、设备管理、告警列表、分屏）
```

---

## 常见任务提示

- 修改 WebRTC 信令逻辑时，同时检查 `main/signaling/` 两端的调用
- 运动检测灵敏度调整需同步修改采集端默认值和观看端设置 UI
- 新增后端 API 时，在 `docs/superpowers/specs/` 更新设计文档
- 推送通知测试需准备 FCM Server Key 和测试设备 Token
