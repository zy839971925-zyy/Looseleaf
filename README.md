# Looseleaf

[![MIT License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-13%2B-brightgreen.svg)](https://developer.android.com/about/versions/13)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-purple.svg)](https://kotlinlang.org)
[![Release](https://img.shields.io/badge/Release-v1.0.3--beta-orange)](https://github.com/zy839971925-zyy/Looseleaf/releases)

面向 Android 13 及以上设备的本地优先活页本笔记应用。用笔记本组织页面，支持文本编辑、导入导出、搜索、备份恢复与可选的 AI 辅助功能。

## 功能概览

- 笔记本和页面管理；卡片式页面浏览与全文编辑
- 导入 TXT、Markdown、PDF、Word、ZIP 及剪贴板内容
- 全局或笔记本内搜索、TXT/ZIP 导出、备份与恢复
- 深色模式、多语言、主屏幕小组件和应用快捷方式
- 可选 AI：自动命名、续写、改写、摘要、润色及知识库问答

## 获取与运行

**安装使用：** 在 [Releases](https://github.com/zy839971925-zyy/Looseleaf/releases) 下载适合设备的 APK。

**从源码构建：** 需要 Android Studio（JDK 17）与 Android SDK 34。

```bash
git clone https://github.com/zy839971925-zyy/Looseleaf.git
cd Looseleaf
./gradlew assembleDebug
```

APK 输出至 `app/build/outputs/apk/debug/`。应用包名为 `com.looseleaf`，最低支持 Android 13（API 33）。

AI 功能需要在应用“设置”中配置兼容的服务；未配置时，核心的本地笔记功能仍可正常使用。

## 文档

- [技术文档](TECHNICAL_DOCS.md)：架构、数据层、UI、AI、动画、构建发布及开发指南
- [更新日志](CHANGELOG.md)
- [国际化指南](INTERNATIONALIZATION_GUIDE.md)
- [Widget 开发](WIDGET_DEVELOPMENT.md)
- [混淆规则说明](PROGUARD_RULES.md)
- [代码审查清单](CODE_REVIEW_CHECKLIST.md)

## 贡献与许可

欢迎提交 Issue 和 Pull Request。提交前请阅读技术文档中的开发与贡献要求。

本项目采用 [MIT License](LICENSE) 开源。
