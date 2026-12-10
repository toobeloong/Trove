# Changelog

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 与[语义化版本](https://semver.org/lang/zh-CN/)。

## [Unreleased]

### 功能

- 首次启动动画：衣橱开门短片（仅首次启动播放，静音，SurfaceView 全屏铺满，已裁除源视频边缘黑边）

### 变更

- 应用显示名称改为中文「衣橱」，启动器图标改为衣橱插画（单色主题图标使用「衣」字剪影）

## [1.0.0] - 2026-12-10

首个公开发布版本。

### 功能

- 衣橱管理：单品分类、颜色、季节、品牌、尺码、价格、图片、收藏与穿着状态
- 搭配管理：组合单品、场合与季节标签、穿着计数
- 穿着记录与统计：常穿搭配 Top 3、分类分布、衣橱总价值
- 家庭成员管理：衣物归属人标记与按人筛选
- 天气建议：Open-Meteo 免费天气 + IP 定位，按温度与降水推荐穿搭
- 多设备同步：自建轻量服务器（SQLite）增量同步，局域网内多设备共享
- 可选服务端访问令牌（`TROVE_TOKEN`），App 与服务器均支持运行时配置
- 自动 / 浅色 / 深色三套主题

### 工程

- Kotlin + Jetpack Compose + Room + Ktor Client
- 同步服务端零依赖（Python 标准库），配置全部通过环境变量
- 敏感配置分离：`local.properties`（不入库）+ App 内设置
- GitHub Actions CI：Gradle 构建 + artifact 上传
- 自动发布流水线：标签触发 APK 构建与 GitHub Release 发布

[Unreleased]: https://github.com/toobeloong/Trove/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/toobeloong/Trove/releases/tag/v1.0.0
