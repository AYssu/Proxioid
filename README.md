# Proxioid

基于 Kotlin + Jetpack Compose 的 Android 插件化工具应用，采用小米 HyperOS (miuix) 设计风格。

## 功能

### 插件

| 插件 | 说明 |
|------|------|
| **ADB 增强** | 无线 ADB 开关、端口配置、设备信息查看、Shell 命令执行 |
| **FRP 配置** | 多配置管理、TOML 自动生成、一键启停、实时日志 |
| **Nginx 服务器** | 多配置管理、语法高亮编辑器、静态文件托管、SPA 路由支持 |

### 界面

- **首页** — 插件统计、运行状态概览
- **插件** — 已安装插件列表，点击进入配置
- **设置** — 主题切换、权限管理、电池优化、日志查看

### 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Kotlin |
| UI | Jetpack Compose + [miuix](https://github.com/compose-miuix-ui/miuix) 0.9.3 |
| 导航 | AndroidX Navigation3 |
| 架构 | MVVM + 手动依赖注入 |
| 构建 | Gradle 9.6.1 / AGP 9.2.1 / Kotlin 2.3.10 |

## 环境要求

- Android Studio Ladybug 或更新版本
- JDK 11+
- Android SDK 37
- 设备 Android 13+ (minSdk 33)

## 构建

```bash
git clone --recurse-submodules https://github.com/your-username/Proxioid.git
cd Proxioid
./gradlew assembleDebug
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## 项目结构

```
app/src/main/java/com/proxioid/app/
├── di/                 # 依赖注入 (AppContainer)
├── plugins/            # 插件架构
│   ├── Plugin.kt       # 插件接口
│   ├── PluginManager.kt
│   ├── adb/            # ADB 增强插件
│   ├── frp/            # FRP 配置插件
│   └── nginx/          # Nginx 服务器插件
├── features/           # 功能页面
│   ├── home/           # 首页仪表盘
│   ├── plugins/        # 插件列表
│   ├── settings/       # 设置
│   ├── about/          # 关于
│   └── logs/           # 日志查看器
├── data/               # 数据层 (Repository, Model)
├── log/                # 日志系统
├── service/            # 前台服务
└── ui/                 # 导航、主题
```

## 权限

| 权限 | 用途 |
|------|------|
| `INTERNET` | FRP 连接 / Nginx 服务 |
| `WRITE_SETTINGS` | ADB Wi-Fi 端口配置 |
| `MANAGE_EXTERNAL_STORAGE` | Nginx 静态文件托管 |
| `FOREGROUND_SERVICE` | 后台运行 Nginx / FRP |
| `POST_NOTIFICATIONS` | 前台服务通知 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 防止后台被杀 |

## License

MIT
