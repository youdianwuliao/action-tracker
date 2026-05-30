# 行为记录 — Action Tracker 🎯

安卓手机操作行为记录、回放、分析工具。

## 功能

- 🔴 录制 — 监听屏幕操作（滑动、点击、发消息等）
- 📁 保存 — 本地 SQLite 存储
- ▶️ 回放 — 时间线回放 + 触摸轨迹
- 📊 统计 — 应用使用情况分析
- 📤 导出 — JSON 导出 / 分享

## 下载

[GitHub Releases](https://github.com/youdianwuliao/action-tracker/releases)

## 使用

1. 安装 APK
2. 打开 APP → 前往设置 → 开启"行为记录"无障碍服务
3. 回到 APP → 点击"开始录制"
4. 正常使用手机，操作会被自动记录
5. 回到 APP → 停止录制 → 查看/回放/导出

## 技术栈

- Kotlin + Jetpack Compose
- Room SQLite
- AccessibilityService
- MediaProjection (截屏)
