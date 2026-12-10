# Trove · 电子衣橱

Trove 是一个本地优先的电子衣橱应用：管理单品与搭配、记录穿着历史、按天气推荐穿搭，
并支持通过自建的轻量服务器在局域网内多设备同步。

Android 端使用 Kotlin + Jetpack Compose；同步服务端为零依赖的 Python 标准库实现，可在 Termux 或任意电脑上运行。

## 功能

- **衣橱管理**：单品分类、颜色、季节、品牌、尺码、价格、图片、收藏与穿着状态
- **搭配管理**：把单品组成搭配，标记场合与季节，一键「今天穿这套」
- **穿着记录**：穿着历史与次数统计，帮你发现真正穿得多的是什么
- **家庭成员**：衣物归属人标记，按人筛选与统计
- **统计视图**：单品总数、衣橱总价值、分类分布、常穿搭配 Top 3
- **天气建议**：Open-Meteo 免费天气与 IP 定位，按温度与降水推荐今日穿搭
- **多设备同步**：自建服务器（SQLite）在局域网内共享同一衣橱，支持可选的访问令牌认证
- **外观**：自动 / 浅色 / 深色三套主题

## 系统要求

- Android 8.0（API 26）及以上，支持 arm64 与模拟器
- 构建：Android Studio（含 JDK 17+）或命令行 Gradle

## 构建与安装

```bash
git clone https://github.com/toobeloong/Trove.git
cd Trove
cp local.properties.example local.properties   # 填写 sdk.dir；可选填同步服务器默认值
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/Trove.apk
```

也可以使用 `./install.sh` 一键安装到已连接的设备（自动处理部分国产 ROM 的安装拦截弹窗）。

`local.properties` 不入库；不填任何服务配置时 App 纯本地运行，所有功能可用（同步需手动配置）。

## 服务配置

App 内的服务器地址与访问令牌可在「统计 → 手机数据库同步」中随时修改，保存后立即生效，无需重新打包。

### App 侧（`local.properties`，构建期默认值）

| Key | 说明 |
|---|---|
| `TROVE_API_BASE` | 默认服务器地址，如 `http://192.168.1.100:8000`；留空则需在 App 内手动填写 |
| `TROVE_API_TOKEN` | 服务端访问令牌（可选，需与服务端 `TROVE_TOKEN` 一致） |

### 服务端（`server/app.py` 环境变量）

| 变量 | 默认值 | 说明 |
|---|---|---|
| `TROVE_PORT` | `8000` | 监听端口 |
| `TROVE_DB` | `./wardrobe.db` | SQLite 数据库文件路径 |
| `TROVE_IMAGES` | `./wardrobe_images` | 图片存储目录 |
| `TROVE_TOKEN` | 空 | 访问令牌；设置后所有 API 与图片请求必须携带 `X-Trove-Token` 头（或 `Authorization: Bearer`），适合在不可完全信任的网络中使用 |

### 外部服务

| 服务 | 用途 | 是否需要 Key |
|---|---|---|
| [Open-Meteo](https://open-meteo.com/) | 天气数据 | 否 |
| [ip-api.com](http://ip-api.com/) | IP 定位（大致城市级） | 否 |

### 部署同步服务器（可选）

服务端仅使用 Python 标准库，无需安装任何依赖。

**在手机上（Termux）运行：**

```bash
pkg install python
cd server
python app.py
```

**在电脑上运行：**

```bash
cd server
TROVE_PORT=8000 TROVE_TOKEN=your-secret-token python3 app.py
```

启动后 App 端在「统计 → 手机数据库同步 → 修改」中填入服务器地址（局域网 IP + 端口），
若服务端设置了 `TROVE_TOKEN`，在同一对话框的「访问令牌」中填入相同值。

> 安全说明：服务器默认无鉴权（与旧版行为一致），请仅在可信局域网内使用；
> 需要更强保护时设置 `TROVE_TOKEN`。服务本身不做端到端加密，公网暴露请自行加反向代理与 TLS。

服务器同时提供一个简单的网页版衣橱（`http://<服务器地址>:<端口>/`），可用于在浏览器中快速查看。

## 数据与备份

- 本地 Room 数据库是第一数据源，断网或服务不可用时不影响核心功能
- 多设备同步采用增量合并（按 id upsert，删除用软删除标记）
- 卸载 App 前请确认数据已同步到服务器，或另行备份

## 目录结构

```
app/                      Android 应用（Kotlin + Compose）
  src/main/java/.../trove/
    data/                 Room 实体、DAO、仓库、同步（Ktor）、天气
    ui/                   衣橱 / 搭配 / 统计 / 天气 / 主题
server/                   零依赖同步服务器（Python 标准库）
  app.py                  服务端入口
  wardrobe.html           网页版衣橱
supabase/                 （历史）Supabase 表结构参考，已由 self-hosted 方案取代
```

## 技术栈

- Kotlin、Jetpack Compose、Material 3
- Room、Ktor Client、kotlinx.serialization、Coil
- 服务端：Python 标准库（http.server + sqlite3）

## 贡献

欢迎提交 Issue 与 PR，开发环境、构建方式与代码约定见 [CONTRIBUTING.md](CONTRIBUTING.md)，版本变更记录见 [CHANGELOG.md](CHANGELOG.md)。

## License

[MIT](LICENSE)
