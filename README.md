# Looseleaf - 安卓活页本笔记应用

[![MIT License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-33%2B-brightgreen.svg)](https://developer.android.com/about/versions/teen)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-purple.svg)](https://kotlinlang.org)

## 项目简介

**Looseleaf** 是一款轻量化、本地优先的安卓活页本形态笔记/知识库应用。主打超大体量文本的快速导入、智能拆分归档与 AI 增强检索。

### 核心特性

- **活页本形态** - 对标 iOS 后台堆叠卡片的交互体验
- **超大文本导入** - 支持 TXT、MD、PDF、Word、ZIP 格式
- **智能拆分** - 空行拆分、章节拆分、Markdown 标题识别、中文章节识别
- **AI 增强** - DeepSeek API 集成，RAG 向量检索，智能命名与标签
- **本地优先** - 纯本地存储，数据完全掌握在自己手中
- **轻量精简** - 目标安装包 ≤ 100MB
- **MIT 开源** - 最大化使用自由度

## 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Kotlin |
| UI 框架 | Jetpack Compose |
| 架构 | MVVM |
| 数据库 | Room |
| 网络 | Retrofit + OkHttp |
| 异步 | Kotlin Coroutines + Flow |
| PDF 解析 | Apache PDFBox |
| Word 解析 | Apache POI |
| ZIP 处理 | Zip4j |
| Markdown 解析 | CommonMark |

## 项目结构

```
app/src/main/java/com/looseleaf/
├── LooseleafApp.kt              # 应用入口，初始化数据库和存储
├── data/
│   ├── dao/                     # Room DAO 接口
│   │   ├── NotebookDao.kt
│   │   ├── PageDao.kt
│   │   ├── TagDao.kt
│   │   └── SettingDao.kt
│   ├── database/                # Room 数据库定义
│   │   └── AppDatabase.kt
│   ├── entity/                  # 数据实体
│   │   ├── NotebookEntity.kt
│   │   ├── PageEntity.kt
│   │   ├── TagEntity.kt
│   │   └── SettingEntity.kt
│   ├── repository/              # 数据仓库
│   │   ├── NotebookRepository.kt
│   │   ├── PageRepository.kt
│   │   └── SettingRepository.kt
│   ├── storage/                 # 文件存储管理
│   │   └── FileStorageManager.kt
│   └── vector/                  # 本地向量存储（RAG）
│       └── LocalVectorStore.kt
├── domain/
│   ├── model/                   # 领域模型
│   │   ├── SettingsModels.kt
│   │   └── DomainModels.kt
│   └── service/                 # 业务服务
│       ├── AiService.kt
│       ├── ContentSplitEngine.kt
│       ├── ContentImportEngine.kt
│       └── ExportBackupService.kt
├── ui/
│   ├── theme/                   # 主题配置
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── navigation/              # 导航路由
│   │   └── NavRoutes.kt
│   └── screen/                  # 屏幕组件
│       ├── home/                # 主页（活页本管理）
│       ├── notebook/            # 活页本内页（卡片堆叠）
│       ├── editor/              # 全屏编辑器
│       ├── search/              # 搜索
│       ├── settings/            # 设置
│       ├── ai_chat/             # AI 知识库问答
│       ├── import/              # 内容导入
│       └── component/           # 可复用组件
└── util/                        # 工具类
    ├── DateUtils.kt
    └── AnimationConstants.kt
```

## 快速开始

### 环境要求

- JDK 17+ (推荐使用 Amazon Corretto 21)
- Android Studio Hedgehog 或更新版本
- Android SDK 33+
- Gradle 8.9+

### 构建步骤

1. 克隆项目或打开 `memo/Looseleaf` 目录
2. 等待 Gradle 同步完成（首次需要下载依赖）
3. 连接 Android 设备或启动模拟器（API 33+）
4. 点击运行按钮或执行 `./gradlew assembleDebug`

### 构建命令

```bash
# Debug 版本
./gradlew assembleDebug

# Release 版本（必须提供外部签名配置）
./gradlew assembleRelease

# 必需的 Gradle properties 或同名环境变量：
# LOOSELEAF_STORE_FILE, LOOSELEAF_STORE_PASSWORD,
# LOOSELEAF_KEY_ALIAS, LOOSELEAF_KEY_PASSWORD

# 验证最终 APK（使用 Android SDK build-tools 中的工具）
apksigner verify --verbose --print-certs app/build/outputs/apk/release/Looseleaf-v1.0.0-release.apk
zipalign -c -p -v 4 app/build/outputs/apk/release/Looseleaf-v1.0.0-release.apk

# 运行测试
./gradlew test

# 清理构建
./gradlew clean
```

## 设计规范

### 动画标准

所有交互动画参数对标 iOS 系统标准：

| 动画类型 | 时长 | 缓动函数 |
|----------|------|----------|
| 页面转场进入 | 400ms | Spring (stiffness: 300, damping: 7) |
| 页面转场退出 | 350ms | Spring (stiffness: 300, damping: 7) |
| 卡片缩放步长 | 6% | ease-out |
| 卡片位移步长 | 32dp | ease-out |
| 卡片旋转步长 | 3° | ease-out |
| 通用点击反馈 | 150ms | ease-in-out |

### 设计语言

- 简约优雅的留白布局
- 柔和自然的绿色主色调 (#4A7C59)
- 温暖的琥珀色点缀 (#D4A574)
- 圆角卡片风格 (16dp)

## 数据存储

- **元数据** → Room 数据库（notebooks, pages, tags, settings）
- **正文内容** → 独立文本文件（应用私有目录）
- **向量索引** → 本地内存 + 磁盘持久化
- **备份文件** → 未加密 ZIP（不包含 AI API Key；请妥善保管）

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

## 开发计划

- [x] 项目骨架和 Gradle 配置
- [x] 数据层（Room + 文件存储）
- [x] ViewModel 和 Repository
- [x] 主页 UI（活页本管理）
- [x] 活页本内页（卡片堆叠）
- [x] 全屏编辑器
- [x] 内容导入和拆分引擎
- [x] AI 模块（DeepSeek API + RAG）
- [x] 设置页面
- [ ] 完整测试覆盖
- [x] ProGuard 优化和外部属性驱动的 Release 签名
- [ ] CI/CD 流水线

## 贡献

欢迎提交 Issue 和 Pull Request！

## 联系方式

- 项目仓库：github.com/looseleaf/looseleaf
- 问题反馈：github.com/looseleaf/looseleaf/issues
