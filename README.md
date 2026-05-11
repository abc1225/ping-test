# Android Network Test Tool

Android网络测试工具，支持Ping测试和Traceroute测试。

## 功能特性

- **Ping测试**：测量目标主机的网络延迟和丢包率
  - 自定义测试次数（默认20次）
  - 无限ping模式
  - 实时显示每轮结果
  - 统计：最小/最大/平均延迟，丢包率

- **Traceroute测试**：追踪网络路径
  - 动态显示每个跳点
  - 显示跳点IP和延迟
  - 自动检测是否到达目标

- **测试历史**：保存最近50条测试记录

## 项目结构

```
ping-test/
├── app/                          # Android应用模块
│   └── src/main/java/com/sloth/ping/
│       ├── network/              # 网络测试执行器
│       │   ├── PingExecutor.kt   # Ping执行逻辑
│       │   └── TracerouteExecutor.kt
│       ├── ui/                   # UI层 (MVVM)
│       │   ├── ping/             # Ping测试页面
│       │   ├── traceroute/      # Traceroute测试页面
│       │   └── history/         # 历史记录页面
│       ├── data/                 # 数据层
│       │   ├── model/            # 数据模型
│       │   ├── repository/       # 数据仓库
│       │   └── database/         # Room数据库
│       └── util/                 # 工具类
└── library/                      # 原生库模块
    └── src/main/jni/            # JNI实现
```

## 技术栈

- **语言**：Kotlin
- **UI**：Jetpack Compose
- **架构**：MVVM + Clean Architecture
- **数据库**：Room
- **异步**：Kotlin Coroutines + Flow

## 快速开始

### 环境要求

- Android SDK 21+
- Gradle 8.x
- Kotlin 1.9.x

### 构建

```bash
# 克隆项目
git clone <repository-url>
cd ping-test

# 构建Debug APK
./gradlew assembleDebug

# 构建Release APK
./gradlew assembleRelease
```

### 运行

构建完成后，APK位于：
```
app/build/outputs/apk/debug/app-debug.apk
```

安装到设备：
```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## 实现原理

### Ping测试

使用 `Runtime.getRuntime().exec()` 执行系统ping命令：

```kotlin
Runtime.getRuntime().exec("ping -c 1 -W 3 $target")
```

- `-c 1`：发送1个数据包
- `-W 3`：等待超时3秒

**关键设计**：所有阻塞I/O操作（读取输出流、等待进程）都在 `Dispatchers.IO` 中执行，避免ANR。

### Traceroute测试

通过JNI调用原生库 `libtraceroute.so`，使用异步回调机制逐个接收跳点数据：

```kotlin
TraceRoute.traceRoute(target, async = true)
```

回调在后台线程执行，通过 `callbackFlow` 将数据发送到UI层。

### 数据流

```
User Input → ViewModel → Executor (IO线程)
                ↓
            Flow<event>
                ↓
            UI更新 (主线程)
```

使用 Kotlin Flow 实现响应式数据流，确保UI始终在主线程更新。

### 数据持久化

使用 Room 数据库存储测试历史：

- 最多保留50条记录
- 自动清理旧数据
- 支持查看历史测试结果