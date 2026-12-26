# 抖音录播（douyin-live-app）

直连 [biliLive-tools](https://github.com/haoanlan/biliLive-tools) 后端 `:18010` 的抖音录播客户端（Android，Jetpack Compose + [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix) / HyperOS 风格）。

功能参照 [2211739979/biliLive-monitor](https://github.com/2211739979/biliLive-monitor) 最新版逐步搬过来，当前进度见 CHANGELOG.md。

## 构建

GitHub Actions 云构建（`main` push 触发，或手动 workflow_dispatch），产物为 `douyinlive-release-apk` artifact。
