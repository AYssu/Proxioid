# Proxioid

远程办公与手机生产力利器。基于 Kotlin + Jetpack Compose 的 Xposed 模块，采用小米 HyperOS (miuix) 设计风格。

将 Android 设备变为便携式开发网关，支持无线 ADB、FRP 内网穿透、Nginx 反向代理，随时随地高效开发。

## 功能

### 插件

| 插件 | 说明 |
|------|------|
| **ADB 增强** | 无线 ADB 开关、配对码捕获、固定端口、设备信息、Shell 命令执行 |
| **FRP 配置** | 多配置管理、可视化/TOML 编辑、一键启停、实时日志 |
| **Nginx 服务器** | 多配置管理、语法高亮编辑器、静态文件托管、SPA 路由、反向代理 |

### 界面

- **首页** — Xposed/Root 状态、插件统计、运行状态概览
- **插件** — 已安装插件列表，点击进入配置
- **设置** — 语言切换、主题切换、通知/存储/电池优化权限管理、日志查看

### 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Kotlin |
| UI | Jetpack Compose + [miuix](https://github.com/compose-miuix-ui/miuix) 0.9.3 |
| 导航 | AndroidX Navigation3 |
| 权限 | [XXPermissions](https://github.com/getActivity/XXPermissions) 28.3 |
| 架构 | MVVM + 手动依赖注入 |
| Root | [libsu](https://github.com/topjohnwu/libsu) 6.0.0 |
| Xposed | [libxposed](https://github.com/libxposed/api) API 102 |
| 构建 | Gradle 9.6.1 / AGP 9.2.1 / Kotlin 2.3.10 |

## 环境要求

- Android Studio Ladybug 或更新版本
- JDK 17+
- Android SDK 37
- 设备 Android 13+ (minSdk 33)

## 构建

```bash
git clone --recurse-submodules https://github.com/your-username/Proxioid.git
cd Proxioid
./gradlew assembleDebug
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## CI/CD

项目已配置 GitHub Actions：

- **CI** (`ci.yml`) — push/PR 到 main 时自动编译 + 单元测试
- **Release** (`release.yml`) — push `v*` tag 时自动签名打包并发布到 GitHub Releases

```bash
# 发布新版本
git tag -a v1.0.0 -m "## 更新内容
- 修复语言切换
- 集成 XXPermissions"
git push origin v1.0.0
```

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
├── xposed/             # Xposed 模块入口 & Hooks
├── data/               # 数据层 (Repository, Model)
├── service/            # 前台服务
└── ui/                 # 导航、主题
```

## 权限

| 权限 | 用途 | 授权方式 |
|------|------|----------|
| `INTERNET` | FRP 连接 / Nginx 服务 | 安装自动授予 |
| `ACCESS_WIFI_STATE` | WiFi 状态检测 | 安装自动授予 |
| `MANAGE_EXTERNAL_STORAGE` | Nginx 静态文件托管 | 设置页手动授权 |
| `FOREGROUND_SERVICE` | 后台运行 Nginx / FRP | 安装自动授予 |
| `POST_NOTIFICATIONS` | 前台服务通知 | 设置页手动授权 |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 防止后台被杀 | 设置页手动授权 |

## License

[Apache License 2.0](LICENSE)
