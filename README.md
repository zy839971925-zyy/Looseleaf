# Looseleaf — 安卓活页本笔记应用

[![MIT License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-33%2B-brightgreen.svg)](https://developer.android.com/about/versions/teen)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-purple.svg)](https://kotlinlang.org)

## 项目简介

**Looseleaf** 是一款轻量化、本地优先的安卓活页本形态笔记/知识库应用。主打超大体量文本的快速导入、智能拆分归档与 AI 增强检索。UI 设计受 Claude Design 启发，采用暖橙色与白色为主调的视觉语言，配合 iOS 标准的弹性动画交互。

### 核心特性

- **📓 活页本形态** — iOS 卡片堆叠交互（HorizontalPager + Spring 动画）
- **📥 超大文本导入** — 支持 TXT、MD、PDF、Word、ZIP 格式
- **🧠 智能拆分** — 空行拆分、章节拆分、Markdown 标题识别、中文章节识别、去重
- **🤖 AI 增强** — DeepSeek API 集成（v4 Flash / v4 Pro）、流式输出、RAG 向量检索、智能命名
- **🔍 全局搜索** — 跨笔记本搜索标题、内容与标签  
- **🔒 本地优先** — 纯本地存储，数据完全掌握在自己手中
- **🌐 国际化** — 简体中文、繁体中文、英文、日文、韩文
- **📱 主屏幕 Widget** — 快捷查看最近编辑笔记
- **MIT 开源** — 最大化使用自由度

## 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Kotlin 2.0.20 |
| UI 框架 | Jetpack Compose + Material 3 |
| 架构 | 单 Activity + MVVM + Navigation Compose |
| 数据库 | Room 2.6.1 |
| 网络 | Retrofit 2.11.0 + OkHttp 4.12.0 |
| 异步 | Kotlin Coroutines 1.8.1 + Flow |
| PDF 解析 | Apache PDFBox 3.0.2 |
| Word 解析 | Apache POI 5.2.5 |
| ZIP 处理 | Zip4j 2.11.5 |
| Markdown 解析 | CommonMark 0.21.0 |
| 图片加载 | Coil 2.7.0 |
| 构建工具 | Gradle 8.9 + AGP 8.7.0 |
| 最低 API | Android 13 (API 33) |

## 项目结构

```
app/src/main/java/com/looseleaf/
├── LooseleafApp.kt                    # Application 入口，异步初始化 DB + 存储
├── AppInitialization.kt               # 初始化状态机 (Initializing / Ready / Failed)
├── data/
│   ├── dao/                           # Room DAO 接口
│   ├── database/                      # Room 数据库 (AppDatabase)
│   ├── entity/                        # 数据实体 (Notebook, Page, Tag, Setting)
│   ├── repository/                    # 数据仓库
│   ├── storage/                       # 文件存储 (FileStorageManager)
│   └── vector/                        # 本地向量存储 (LocalVectorStore, RAG)
├── domain/
│   ├── model/                         # 领域模型 & 备份模型
│   └── service/                       # 业务服务 (AI, 导入, 拆分, 导出/备份)
├── ui/
│   ├── theme/                         # Claude Design 主题 (Theme / Type / LooseleafTokens)
│   ├── navigation/                    # Navigation Compose 路由
│   ├── component/                     # 可复用 UI 组件 (NotebookCoverCard, 操作状态)
│   ├── screen/                        # 各屏幕
│   │   ├── home/                      # 主页（活页本管理 + 底部导航）
│   │   ├── notebook/                  # 活页本内页（卡片堆叠）
│   │   ├── editor/                    # 全屏编辑器（含 AI 流式输出）
│   │   ├── search/                    # 全局搜索
│   │   ├── import/                    # 内容导入（文件/剪贴板/手动输入）
│   │   ├── settings/                  # 设置（AI / 外观 / 导入 / 数据管理）
│   │   ├── ai_chat/                   # AI 知识库问答
│   │   └── export/                    # 批量导出
│   └── widget/                        # 主屏幕 Widget
└── util/                              # 工具类 (动画常量 / 日期工具)
```

## 设计规范

### 色彩系统（Claude Design 灵感）

| Token | 亮色模式 | 深色模式 |
|-------|----------|----------|
| Primary | `#D97757`（暖橙） | `#E8A088` |
| 背景 | `#FAF8F5`（暖白） | `#1A1814`（深炭） |
| 表面 | `#FFFDF8`（纸白） | `#24211C` |
| 文字 | `#2C2C2C` | `#F0EBE3` |

### 动画标准（iOS 原生风格）

所有交互动画对标 iOS 系统标准：

| 动画类型 | 时长 | 弹性参数 |
|----------|------|----------|
| 页面转场进入 | 400ms | Spring (stiffness: 300, damping: 7) |
| 页面转场退出 | 350ms | Spring (stiffness: 300, damping: 7) |
| 卡片缩放步长 | 每层 6% | ease-out |
| 卡片位移步长 | 每层 32dp | ease-out |
| 卡片旋转步长 | 每层 3° | ease-out |
| 卡片淡出步长 | 每层 alpha -0.15 | ease-out |
| 通用点击反馈 | 150ms | ease-in-out |

## 快速开始

### 环境要求

- JDK 17+（推荐 Amazon Corretto 21）
- Android Studio Hedgehog 或更新版本
- Android SDK 33+
- Gradle 8.9+

### 构建步骤

```bash
# Debug 版本
./gradlew assembleDebug

# Release 版本（必须提供外部签名配置）
# 需设置以下 Gradle properties 或同名环境变量：
#   LOOSELEAF_STORE_FILE
#   LOOSELEAF_STORE_PASSWORD
#   LOOSELEAF_KEY_ALIAS
#   LOOSELEAF_KEY_PASSWORD
./gradlew assembleRelease

# 验证 APK
apksigner verify --verbose --print-certs app/build/outputs/apk/release/Looseleaf-v1.0.2-beta-release.apk
zipalign -c -p -v 4 app/build/outputs/apk/release/Looseleaf-v1.0.2-beta-release.apk

# 运行单元测试
./gradlew test
```

### 安装构建产物

将 APK 传输到 Android 设备（API 33+）后：

```bash
adb install app/build/outputs/apk/debug/Looseleaf-v1.0.2-beta-debug.apk
```

## AI 功能配置

在「设置 → AI 设置」中填写：

1. **API Key** — DeepSeek API 密钥
2. **Base URL** — 默认为 `https://api.deepseek.com/v1`
3. **模型选择** — `deepseek-v4-flash`（快速）或 `deepseek-v4-pro`（高质）

## 数据存储

- **元数据** → Room 数据库（SQLite，notebooks / pages / tags / settings）
- **正文内容** → 独立 UTF-8 文本文件（应用私有目录 `files/content/`）
- **向量索引** → 本地 TF-IDF + 余弦相似度（内存 + 磁盘持久化）
- **备份文件** → 未加密 ZIP（不含 AI API Key）

## 开源协议

本项目采用 [MIT 开源协议](LICENSE)。

```
Copyright (c) 2025 Looseleaf Contributors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
```

## 贡献

欢迎提交 Issue 和 Pull Request！请确保更改经过单元测试验证。
