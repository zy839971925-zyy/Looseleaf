# Looseleaf 项目技术文档

## 1. 项目概述

**Looseleaf** 是一款基于 Android 原生开发的活页本形态笔记/知识库应用。采用 Kotlin + Jetpack Compose 技术栈，遵循 MVVM 架构模式。

### 1.1 技术规格

| 项目 | 规格 |
|------|------|
| 最低 API 级别 | Android 13 (API 33) |
| 目标 API 级别 | Android 14 (API 34) |
| 编译 SDK | 34 |
| 语言 | Kotlin 2.0.20 |
| JVM 目标 | Java 17 |
| UI 框架 | Jetpack Compose (1.7.5) |
| 架构模式 | MVVM |
| 数据库 | Room 2.6.1 |
| 异步 | Kotlin Coroutines 1.8.1 + Flow |
| 网络 | OkHttp 4.12.0 + Retrofit 2.11.0 |
| 导航 | Navigation Compose 2.8.4 |
| 构建工具 | Gradle 8.9, AGP 8.7.0 |
| 开源协议 | MIT |

## 2. 项目结构

```
Looseleaf/
├── build.gradle                          # 项目级构建配置
├── settings.gradle                       # 项目设置
├── gradle.properties                     # Gradle 属性
├── gradlew / gradlew.bat                 # Gradle Wrapper
├── gradle/wrapper/
│   └── gradle-wrapper.properties         # Wrapper 配置
│   └── gradle-wrapper.jar                # Wrapper JAR
├── app/
│   ├── build.gradle                      # 应用级构建配置
│   ├── proguard-rules.pro                # 混淆规则
│   └── src/main/
│       ├── AndroidManifest.xml           # 应用清单
│       ├── java/com/looseleaf/
│       │   ├── LooseleafApp.kt           # Application 入口
│       │   ├── data/
│       │   │   ├── dao/                  # Room DAO 接口
│       │   │   │   ├── NotebookDao.kt    # 活页本 DAO
│       │   │   │   ├── PageDao.kt        # 活页纸 DAO
│       │   │   │   ├── TagDao.kt         # 标签 DAO
│       │   │   │   └── SettingDao.kt     # 设置 DAO
│       │   │   ├── database/
│       │   │   │   └── AppDatabase.kt    # Room 数据库
│       │   │   ├── entity/               # 数据实体
│       │   │   │   ├── NotebookEntity.kt
│       │   │   │   ├── PageEntity.kt
│       │   │   │   ├── TagEntity.kt
│       │   │   │   └── SettingEntity.kt
│       │   │   ├── repository/           # 数据仓库
│       │   │   │   ├── NotebookRepository.kt
│       │   │   │   ├── PageRepository.kt
│       │   │   │   └── SettingRepository.kt
│       │   │   ├── storage/
│       │   │   │   └── FileStorageManager.kt
│       │   │   └── vector/
│       │   │       └── LocalVectorStore.kt
│       │   ├── domain/
│       │   │   ├── model/                # 领域模型
│       │   │   │   ├── SettingsModels.kt
│       │   │   │   └── DomainModels.kt
│       │   │   └── service/              # 业务服务
│       │   │       ├── AiService.kt
│       │   │       ├── ContentSplitEngine.kt
│       │   │       ├── ContentImportEngine.kt
│       │   │       └── ExportBackupService.kt
│       │   ├── ui/
│       │   │   ├── theme/                # 主题
│       │   │   │   ├── Theme.kt
│       │   │   │   └── Type.kt
│       │   │   ├── navigation/
│       │   │   │   └── NavRoutes.kt
│       │   │   └── screen/               # 屏幕
│       │   │       ├── home/             # 主页
│       │   │       │   ├── HomeActivity.kt
│       │   │       │   ├── HomeViewModel.kt
│       │   │       │   └── HomeScreen.kt
│       │   │       ├── notebook/         # 活页本内页
│       │   │       │   └── NotebookScreen.kt
│       │   │       ├── editor/           # 编辑器
│       │   │       │   └── EditorScreen.kt
│       │   │       ├── search/           # 搜索
│       │   │       │   └── SearchScreen.kt
│       │   │       ├── settings/         # 设置
│       │   │       │   └── SettingsScreen.kt
│       │   │       ├── ai_chat/          # AI 知识库
│       │   │       │   └── AiChatScreen.kt
│       │   │       ├── import/           # 导入
│       │   │       │   └── ImportScreen.kt
│       │   │       └── component/        # 组件
│       │   │           └── NotebookCoverCard.kt
│       │   └── util/                     # 工具
│       │       ├── DateUtils.kt
│       │       └── AnimationConstants.kt
│       └── res/
│           ├── drawable/
│           ├── mipmap-*/                 # 应用图标
│           ├── values/                   # 资源
│           ├── values-night/             # 夜间资源
│           └── xml/                      # XML 配置
├── README.md                             # 项目说明
├── LICENSE                               # MIT 协议
└── TECHNICAL_DOCS.md                     # 本文档
```

## 3. 数据层设计

### 3.1 Room 数据库架构

```
┌─────────────┐     ┌──────────────┐     ┌─────────┐
│ Notebook    │─────│ Page         │     │ Tag     │
│ (活页本)    │     │ (活页纸)     │     │ (标签)  │
├─────────────┤     ├──────────────┤     ├─────────┤
│ id (PK)     │     │ id (PK)      │     │ id (PK) │
│ name        │     │ notebookId   │     │ pageId  │
│ coverColor  │     │ title        │     │ name    │
│ coverImage  │     │ fileName     │     └─────────┘
│ sortOrder   │     │ sortOrder    │
│ pageCount   │     │ wordCount    │
│ createdAt   │     │ tagIds       │
│ updatedAt   │     │ vectorId     │
└─────────────┘     │ createdAt    │
                    │ updatedAt    │
                    └──────────────┘

┌─────────────┐
│ Setting     │
├─────────────┤
│ key (PK)    │
│ value       │
│ updatedAt   │
└─────────────┘
```

### 3.2 文件存储策略

- **元数据** → Room 数据库（SQLite）
- **正文内容** → 应用私有目录 `/data/data/com.looseleaf/files/content/`
- **每个文件** → UUID 命名，UTF-8 编码
- **备份目录** → `/data/data/com.looseleaf/files/backups/`

### 3.3 向量存储（RAG）

采用本地 TF-IDF 向量索引，支持：
- 中文分词（字符二元组 + 词元）
- 余弦相似度检索
- 增量索引构建
- 生产环境可替换为本地嵌入模型

## 4. 核心算法

### 4.1 内容拆分引擎

```
输入: 文本内容 + 拆分规则
输出: PageChunk[] (标题 + 内容 + 排序)

拆分策略:
├── 整体导入: 全文作为单页
├── 空行拆分: 连续 N 个空白行 → 分隔
├── 章节拆分:
│   ├── Markdown 标题 (#, ##)
│   └── 中文章节正则 (第X章/X节)
└── 组合拆分: Markdown + 中文章节
    └── 去重: 段落级哈希去重
```

### 4.2 搜索优先级

```
搜索流程:
1. 优先匹配活页纸标题 (title LIKE '%query%')
2. 其次匹配标签 (tags.name LIKE '%query%')
3. 结果按 sortOrder 排序
```

## 5. UI 架构

### 5.1 屏幕层级

```
HomeActivity (活页本管理)
├── 2 列网格卡片布局
├── 长按操作菜单
├── 新建对话框
└── 底部全局搜索/设置

NotebookActivity (活页本内页)
├── iOS 风格卡片堆叠
├── 横向滑动切换
├── 底部进度条
└── FAB 新建菜单

EditorActivity (全屏编辑)
├── BasicTextField 编辑
├── AI 操作菜单
└── 保存/返回

SettingsScreen
├── AI 配置
├── 外观设置
├── 导入设置
├── 性能设置
├── 数据管理
└── 关于

AiChatScreen (RAG 问答)
├── 消息气泡
├── 流式输出
└── 打字机效果

SearchScreen
├── 搜索输入
└── 堆叠卡片结果
```

### 5.2 动画参数

| 动画类型 | 持续时间 | 弹性系数 | 阻尼比 |
|----------|----------|----------|--------|
| 页面进入 | 400ms | stiffness: 300 | damping: 7 |
| 页面退出 | 350ms | stiffness: 300 | damping: 7 |
| 卡片缩放 | 每层 6% | - | - |
| 卡片位移 | 每层 32dp | - | - |
| 卡片旋转 | 每层 3° | - | - |
| 点击反馈 | 150ms | - | - |

## 6. AI 集成

### 6.1 DeepSeek API

```
配置项:
├── API Key (用户填写)
├── Base URL (默认 https://api.deepseek.com/v1)
├── 模型选择: deepseek-chat / deepseek-pro
└── 嵌入模型: text-embedding-v3

API 端点:
├── POST /chat/completions  → 对话/生成
├── POST /embeddings        → 向量嵌入
└── Accept: text/event-stream → 流式输出
```

### 6.2 AI 功能矩阵

| 功能 | 触发方式 | 输出 |
|------|----------|------|
| 自动命名 | 拆分后/手动 | 标题 |
| 自动打标签 | 手动触发 | 3-5 个标签 |
| 知识库问答 | 提问 | 流式 RAG 回答 |
| 续写 | 编辑器菜单 | 文本 |
| 改写 | 编辑器菜单 | 文本 |
| 总结 | 编辑器菜单 | 摘要 |
| 润色 | 编辑器菜单 | 文本 |

## 7. 构建与部署

### 7.1 环境要求

```bash
# Java
java -version  # 21+ (Amazon Corretto 21 推荐)

# Android SDK
sdkmanager --list_installed

# Gradle
./gradlew --version  # 8.9+
```

### 7.2 构建命令

```bash
# Debug 构建
./gradlew assembleDebug

# Release 构建（必须提供外部签名）
./gradlew assembleRelease

# Gradle properties 或同名环境变量：
# LOOSELEAF_STORE_FILE, LOOSELEAF_STORE_PASSWORD,
# LOOSELEAF_KEY_ALIAS, LOOSELEAF_KEY_PASSWORD

# 构建后强制校验
apksigner verify --verbose --print-certs app/build/outputs/apk/release/Looseleaf-v1.0.0-release.apk
zipalign -c -p -v 4 app/build/outputs/apk/release/Looseleaf-v1.0.0-release.apk

# 运行测试
./gradlew test

# 清理
./gradlew clean
```

### 7.3 包体优化

- ProGuard 启用，最小化依赖
- 仅打包 armeabi-v7a, arm64-v8a, x86_64 ABI
- 排除不必要的资源文件
- 目标安装包 ≤ 100MB

## 8. 性能优化

### 8.1 大文本处理

- 正文独立文件存储，避免 Room 大字段性能问题
- 按需加载（lazy loading）
- 分页查询

### 8.2 列表性能

- LazyVerticalGrid 用于主页活页本列表
- 懒加载活页纸卡片
- 预加载前后卡片

### 8.3 内存管理

- Flow 响应式数据流，自动生命周期感知
- ViewModel 配置变更保留
- 向量索引按需构建

## 9. 安全考虑

- 纯本地存储，无云端同步
- API Key 存储在 Room 数据库中（明文，本地安全）
- 文件存储在应用私有目录
- 无网络上传逻辑

## 10. 后续开发计划

- [ ] 完善导航系统（Navigation Compose 完整路由）
- [ ] 实现文件选择器（Storage Access Framework）
- [ ] 实现完整的剪贴板编辑流程
- [ ] 实现 AI 流式输出（Server-Sent Events）
- [ ] 实现导出/备份/恢复的完整流程
- [ ] 添加单元测试和 UI 测试
- [x] 实现外部属性驱动的 Release 签名发布
- [x] 添加应用启动画面（仍需设备视觉验证）
- [ ] 实现深色模式的完整适配
- [ ] 添加数据迁移机制
