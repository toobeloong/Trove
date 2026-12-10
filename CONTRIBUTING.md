# 贡献指南

感谢你愿意为 Trove 做贡献！本文档说明开发环境、构建方式与协作流程。

## 环境准备

- Android Studio（含 JDK 17+），或独立安装 JDK 17+ 与 Android SDK
- Android SDK Platform 35、Build-Tools 35
- 新建 `local.properties`（可复制 `local.properties.example`），至少填写 `sdk.dir`

## 构建与安装

```bash
cp local.properties.example local.properties
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/Trove.apk
```

模拟器或真机均可；首次构建需要下载 Gradle 与依赖。

服务端（可选）无需安装依赖，直接运行：

```bash
python3 server/app.py
```

服务端配置全部通过环境变量（`TROVE_PORT` / `TROVE_DB` / `TROVE_IMAGES` / `TROVE_TOKEN`），详见 README。

CI 在每次 push 与 PR 时自动构建 APK 并运行 lint，PR 需要 CI 通过才能合并。

## 代码约定

- Kotlin + Jetpack Compose；界面优先复用现有设计系统（`ui/theme/`）与通用组件
- 数据库改动必须考虑已有用户数据的兼容性（Room 迁移），避免升级即崩溃或丢数据
- 涉及网络请求时保持与服务端 `server/app.py` 的接口语义一致（按 id upsert、剂量增量时间戳）
- 敏感配置一律走 `local.properties` / 环境变量 / App 内设置，不写入源码
- 注释只用于解释不明显的意图，代码本身应尽量自解释

## 提交与 PR 流程

1. Fork 仓库并从 `main` 创建功能分支
2. 提交前确保 `./gradlew assembleDebug` 通过
3. PR 描述中说明变更目的与验证方式
4. PR 保持小而聚焦，一个 PR 只做一件事

## 发布流程（维护者）

1. 更新 `app/build.gradle.kts` 中的 `versionName` / `versionCode`
2. 在 `CHANGELOG.md` 中补充本次变更
3. 提交并推送
4. 打标签并推送：

   ```bash
   git tag v1.x.x
   git push origin v1.x.x
   ```

5. GitHub Actions 会自动完成：构建 debug APK → 重命名产物 → 创建 GitHub Release 并上传附件
