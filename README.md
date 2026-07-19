# 📓 Looseleaf — 安卓活页本笔记应用

[![MIT License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-33%2B-brightgreen.svg)](https://developer.android.com/about/versions/teen)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose-BOM_2024.09-ff69b4)](https://developer.android.com/jetpack/compose)
[![Release](https://img.shields.io/badge/Release-v1.0.3--beta-orange)](https://github.com/zy839971925-zyy/Looseleaf/releases)

> **Looseleaf** 是一款轻量化、本地优先的安卓活页本形态笔记/知识库应用。  
> 灵感来源于实体活页本（Loose-leaf binder），用户创建**笔记本（Notebook）**，每个笔记本内含多张**活页纸（Page）**。  
> UI 设计受 **Claude Design** 启发，采用暖橙色与白色为主调的视觉语言，配合 **iOS 标准弹性动画交互**。

---

## 📖 目录

- [核心特性](#-核心特性)
- [UI 预览](#-ui-预览)
- [技术栈](#-技术栈)
- [项目架构](#-项目架构)
- [项目结构详解](#-项目结构详解)
- [数据层详解](#-数据层详解)
- [UI 层详解](#-ui-层详解)
- [AI 模块详解](#-ai-模块详解)
- [动画系统](#-动画系统)
- [国际化](#-国际化)
- [快速开始](#-快速开始)
- [构建与发布](#-构建与发布)
- [设计规范](#-设计规范)
- [常见开发任务](#-常见开发任务)
- [贡献指南](#-贡献指南)
- [开源协议](#-开源协议)

---

## ✨ 核心特性

### 📓 活页本管理
| 功能 | 说明 |
|------|------|
| 新建笔记本 | FAB + 底部 Sheet 对话框，输入名称即创建 |
| 封面颜色 | 8 种预设颜色，创建时随机分配 |
| 自定义封面 | 支持从相册选择图片作为封面（Coil 异步加载） |
| 长按菜单 | 重命名 / 改封面颜色 / 自定义封面图 / 调整排序 / 导出 / 删除 |
| 网格布局 | LazyVerticalGrid 2 列卡片排列 |
| 翻页计数 | 每张封面右下角显示页数 |

### 📄 iOS 连续堆叠卡片（Notebook 内页） — v1.0.3
| 功能 | 说明 |
|------|------|
| 连续滚动 | `LazyRow` + `SnapFlingBehavior`，惯性滑动，不再离散翻页 |
| 三卡同屏 | `BoxWithConstraints` 自适应：卡宽 72% 视口，~3 张卡可见 |
| 距离驱动变换 | `scale`/`alpha`/`translationX`/`rotationZ`/`zIndex` 连续插值 |
| 松手吸附 | 自然吸附最近卡片到居中位置 |
| 底部进度条 | `Slider` 可拖动跳转任意页面 |
| 页面信息 | 标题 + "页码/总数" 显示 |
| 长按菜单 | 重命名 / 删除 / 上移 / 下移 / 移动到其他笔记本 |

### ✍️ 全屏编辑器
| 功能 | 说明 |
|------|------|
| 文本编辑 | BasicTextField，支持长文本 |
| 自动保存 | 离开页面时自动保存内容 |
| 字数统计 | 标题栏显示 "N words" |
| 导出 TXT | SAF CreateDocument 选择器导出 |
| 分享 | 系统分享面板发送文本 |
| 重命名 | 内联对话框修改页面标题 |

### 🤖 AI 增强
| 功能 | 触发方式 | 技术实现 |
|------|----------|----------|
| 自动命名 | 导入后自动 | AI 生成页面标题 |
| 续写 | 编辑器菜单 | SSE 流式输出 + 打字机效果 |
| 改写 | 编辑器菜单 | 全文重写 |
| 总结 | 编辑器菜单 | AI 摘要生成 |
| 润色 | 编辑器菜单 | 语法/风格优化 |
| 知识库问答 | AI Chat 界面 | RAG 向量检索 + LLM 回答 |
| 模型选择 | Settings | deepseek-v4-flash / deepseek-v4-pro |

### 📥 内容导入
| 导入方式 | 支持格式 | 特殊功能 |
|----------|----------|----------|
| 文件选择 | .txt .md .pdf .docx .doc .zip | 高级拆分选项 |
| 剪贴板 | 纯文本 | Android 14+ 隐私兼容 |
| 手动输入 | 文本 | 可选标题 |
| 外部共享 | ACTION_SEND | 其他应用分享至此 |

### 🔍 搜索
- 全局搜索 / 笔记本内搜索
- 匹配标题、内容、标签
- debounce(300ms) 防抖
- 最少 2 字符触发

### 🌐 国际化
| 语言 | 资源目录 | 状态 |
|------|----------|------|
| 🇨🇳 简体中文 | `values-zh-rCN/` | ✅ 完整 |
| 🇹🇼 繁体中文 | `values-zh-rTW/` | ✅ 完整 |
| 🇺🇸 英文 | `values-en-rUS/` | ✅ 完整 |
| 🇯🇵 日语 | `values-ja-rJP/` | ✅ 完整 |
| 🇰🇷 韩语 | `values-ko-rKR/` | ✅ 完整 |

### 🔧 其他功能
- **深色模式** — 自动 / 强制亮色 / 强制深色
- **减少动画** — 无障碍偏好
- **Widget** — 主屏幕小组件（WorkManager 异步更新）
- **备份/恢复** — 全量 ZIP 备份
- **批量导出** — 多笔记本选择 → ZIP
- **快捷方式** — 长按图标（新建 / AI / 导入）

---

## 📸 UI 预览

> 暂无可用的模拟器/真机截图。  
> 欢迎贡献者提交截图 PR！

| 屏幕 | 概述 |
|------|------|
| **主页** | 2 列笔记本网格 + 底部导航栏 + FAB |
| **笔记本内页** | iOS 卡片堆叠横向滑动 + 进度条 + 底部操作栏 |
| **编辑器** | 全屏文本编辑 + AI 操作菜单 + 流式对话框 |
| **搜索** | 搜索输入框 + 结果列表 |
| **设置** | AI 配置 / 外观 / 导入 / 数据管理 / 关于 |

---

## 🛠️ 技术栈

### 语言 & 运行时

| 项目 | 版本 | 说明 |
|------|------|------|
| Kotlin | 2.0.20 | 主要开发语言 |
| JVM Target | 17 | JDK 兼容性 |
| Java Source | 17 | 源码兼容性 |

### Android SDK

| 项目 | 值 | 说明 |
|------|-----|------|
| `compileSdk` | 34 | 编译目标 API |
| `targetSdk` | 34 | 运行时目标 API |
| `minSdk` | 33 (Android 13) | 最低支持版本 |
| `applicationId` | `com.looseleaf` | 应用包名 |

### 核心依赖

| 依赖 | 版本 | 用途 |
|------|------|------|
| Jetpack Compose BOM | 2024.09.00 | UI 框架 |
| Material 3 | (via BOM) | 设计系统 |
| Navigation Compose | 2.8.4 | 路由导航 |
| Room | 2.6.1 | SQLite 数据库 |
| KSP | 2.0.20-1.0.25 | 编译期注解处理 |
| Coroutines | 1.8.1 | 异步协程 |
| Lifecycle (Compose) | 2.8.5 | ViewModel + 生命周期 |
| Retrofit | 2.11.0 | HTTP 客户端 |
| OkHttp | 4.12.0 | HTTP 底层 |
| Gson | 2.11.0 | JSON 序列化 |
| Apache PDFBox | 3.0.2 | PDF 内容提取 |
| Apache POI | 5.2.5 | Word 文档提取 |
| Zip4j | 2.11.5 | ZIP 压缩/解压 |
| CommonMark | 0.21.0 | Markdown 解析 |
| Coil | 2.7.0 | 图片加载 |
| WorkManager | 2.9.0 | 后台任务 |
| SplashScreen | 1.0.1 | 启动画面 |

### 构建工具

| 工具 | 版本 |
|------|------|
| Gradle | 8.9 |
| AGP | 8.7.0 |
| ProGuard/R8 | release 启用 |

---

## 🏗️ 项目架构

### 模式：单 Activity + MVVM + Repository

```
┌─────────────────────────────────────────────────┐
│  HomeActivity (单 Activity 入口)                 │
│  ├── LooseleafTheme (Claude Design 配色)        │
│  ├── AppInitialization (异步初始化状态机)        │
│  │   ├── Initializing → 显示加载 UI              │
│  │   ├── Ready → 进入 MainNavGraph               │
│  │   └── Failed → 显示错误 UI                    │
│  └── MainNavGraph (Navigation Compose)           │
│       ├── Home → Notebook → Editor               │
│       ├── Search / Settings / AiChat             │
│       └── Import / Export / BackupRestore        │
└─────────────────────────────────────────────────┘
                        │
           ┌────────────┴────────────┐
           ▼                        ▼
    ┌──────────────┐      ┌──────────────────┐
    │ ViewModel    │      │    UI (Compose)   │
    │ (StateFlow)  │◄────►│  Screen compos.   │
    └──────┬───────┘      └──────────────────┘
           │
    ┌──────▼───────┐
    │  Repository  │
    └──────┬───────┘
           │
    ┌──────┴───────┐
    │  Room DAO    │
    │  + File I/O  │
    └──────────────┘
```

### 数据流示例（页面加载）

```
NotebookScreen                   NotebookViewModel            PageRepository + PageDao
    │                                  │                            │
    │  compose(notebookId)             │                            │
    │─────────────────────────────────►│                            │
    │                                  │  getPages(notebookId)      │
    │                                  │───────────────────────────►│
    │                                  │                            │──► Room Query
    │                                  │◄─────────── Flow<List> ───│
    │                                  │                            │
    │  uiState: StateFlow<UiState>     │                            │
    │◄─────────────────────────────────│                            │
    │                                  │                            │
    │  collectAsStateWithLifecycle()   │                            │
    │  渲染页面                          │                            │
```

### 导航路由结构

```
MainNavGraph
├── Home                          → 笔记本网格主页
├── Notebook/{notebookId}         → iOS 卡片堆叠内页
├── Editor/{notebookId}/{pageId}  → 全屏编辑器
├── Search/{mode}/{notebookId}    → 搜索（mode: global | notebook）
├── Settings                      → 设置页
├── AiChat/{notebookId}           → AI 知识库问答
├── Import                        → 内容导入
├── BackupRestore                 → 备份与恢复
├── BatchExport                   → 批量导出
└── Export/{notebookId}           → 单本导出
```

---

## 📂 项目结构详解

```
Looseleaf/
│
├── 📄 build.gradle                          # 根构建脚本
│   ├── buildscript.ext                      # 统一依赖版本号
│   ├── AGP 8.7.0 + Kotlin 2.0.20           # 插件版本
│   └── KSP 2.0.20-1.0.25                   # 注解处理器
│
├── 📄 settings.gradle                       # 项目设置
│   ├── google() / mavenCentral() / JitPack  # 仓库源
│   └── include ':app'                       # 单模块
│
├── 📄 gradle.properties                     # Gradle 全局属性
│   ├── org.gradle.jvmargs=-Xmx4096m         # JVM 内存
│   ├── org.gradle.parallel=true             # 并行构建
│   └── android.nonTransitiveRClass=true     # R 类优化
│
├── 📁 gradle/wrapper/
│   ├── gradle-wrapper.properties            # Gradle 8.9 分发
│   └── gradle-wrapper.jar                   # Wrapper 可执行 JAR
│
├── app/
│   ├── 📄 build.gradle                      # 应用模块构建
│   │   ├── signingConfigs.release           # 外部签名（无密钥在仓库）
│   │   ├── minifyEnabled true (release)     # ProGuard 混淆
│   │   └── abiFilters 'arm64-v8a', etc.     # ABI 过滤
│   │
│   ├── 📄 proguard-rules.pro                # ProGuard 规则
│   │
│   └── src/
│       ├── main/
│       │   ├── 📄 AndroidManifest.xml       # 应用清单
│       │   │
│       │   └── 📁 java/com/looseleaf/
│       │       │
│       │       ├── 📄 LooseleafApp.kt       # Application 入口
│       │       │   ├── 继承 Application      # Android 入口
│       │       │   ├── 初始化 AppDatabase    # Room 数据库
│       │       │   ├── 初始化 FileStorage   # 文件存储
│       │       │   └── SupervisorJob + IO   # 协程作用域
│       │       │
│       │       ├── 📄 AppInitialization.kt   # 初始化状态机
│       │       │   ├── AppInitState         # Initializing / Ready / Failed
│       │       │   └── 异步初始化流程        # 非阻塞
│       │       │
│       │       ├── 📁 data/                 # ── 数据层 ──
│       │       │   ├── 📁 dao/              # Room DAO
│       │       │   │   ├── NotebookDao.kt   # 笔记本 CRUD + 分页统计
│       │       │   │   ├── PageDao.kt       # 页面 CRUD + 搜索 + 排序交换 + 移动
│       │       │   │   ├── TagDao.kt        # 标签 CRUD
│       │       │   │   └── SettingDao.kt    # 键值设置
│       │       │   │
│       │       │   ├── 📁 database/
│       │       │   │   └── AppDatabase.kt   # @Database(entities = [Notebook, Page, Tag, Setting])
│       │       │   │
│       │       │   ├── 📁 entity/
│       │       │   │   ├── NotebookEntity.kt # id, name, coverColor, coverImage, sortOrder, pageCount, timestamps
│       │       │   │   ├── PageEntity.kt    # id, notebookId, title, fileName, sortOrder, wordCount, tagIds, vectorId, timestamps
│       │       │   │   ├── TagEntity.kt     # id, name, pageIds
│       │       │   │   └── SettingEntity.kt # key(PK), value, updatedAt
│       │       │   │
│       │       │   ├── 📁 repository/
│       │       │   │   ├── NotebookRepository.kt  # 笔记本 CRUD 委托
│       │       │   │   ├── PageRepository.kt      # 页面 CRUD + 排序 + 移动 + 文件 I/O
│       │       │   │   └── SettingRepository.kt   # 设置 CRUD
│       │       │   │
│       │       │   ├── 📁 storage/
│       │       │   │   └── FileStorageManager.kt  # 页面内容读/写（UUID 文件）
│       │       │   │
│       │       │   └── 📁 vector/
│       │       │       └── LocalVectorStore.kt    # TF-IDF 向量存储 (RAG)
│       │       │
│       │       ├── 📁 domain/              # ── 业务层 ──
│       │       │   ├── 📁 model/
│       │       │   │   ├── DomainModels.kt        # Notebook / Page / Tag 领域模型
│       │       │   │   ├── BackupModels.kt        # 备份/恢复模型
│       │       │   │   ├── NotebookModels.kt      # 笔记本相关模型
│       │       │   │   └── SettingsModels.kt      # DarkMode 枚举等
│       │       │   │
│       │       │   └── 📁 service/
│       │       │       ├── AiService.kt           # DeepSeek API 客户端 + SSE 流式
│       │       │       ├── ContentImportEngine.kt # PDF/Word/TXT/MD/ZIP → 页面
│       │       │       ├── ContentSplitEngine.kt  # 文本拆分（空行/章节/组合）
│       │       │       └── ExportBackupService.kt # 导出/备份 ZIP
│       │       │
│       │       ├── 📁 ui/                 # ── UI 层 ──
│       │       │   ├── 📁 theme/
│       │       │   │   ├── Theme.kt              # LooseleafTheme + DarkModePreference + ReducedMotion + FontSize
│       │       │   │   ├── Type.kt               # LooseleafTypography（零 letterSpacing 标尺）
│       │       │   │   └── LooseleafTokens.kt    # 间距/圆角 tokens
│       │       │   │
│       │       │   ├── 📁 navigation/
│       │       │   │   └── NavGraph.kt           # Route sealed class + MainNavGraph
│       │       │   │
│       │       │   ├── 📁 component/
│       │       │   │   ├── NotebookCoverCard.kt  # 活页本封面（物理活页脊 + 环孔）
│       │       │   │   ├── LooseleafScaffold.kt  # 共享 Scaffold 封装
│       │       │   │   └── OperationState.kt     # Snackbar/加载状态
│       │       │   │
│       │       │   └── 📁 screen/
│       │       │       ├── 📁 home/
│       │       │       │   ├── HomeActivity.kt   # 单 Activity 入口 + 共享导入
│       │       │       │   ├── HomeScreen.kt     # 2 列网格 + 底部导航 + 长按菜单
│       │       │       │   ├── HomeViewModel.kt  # 笔记本列表状态
│       │       │       │   └── HomeUiState.kt    # 主页 UI 状态
│       │       │       │
│       │       │       ├── 📁 notebook/
│       │       │       │   ├── NotebookScreen.kt         # 顶部栏 + 对话框 + 连续卡片委托
│       │       │       │   ├── StackedPageBrowser.kt      # 连续堆叠卡片浏览器
│       │       │       │   ├── NotebookViewModel.kt       # 页面状态 + 排序/移动
│       │       │       │   └── NotebookUiState.kt         # 笔记本 UI 状态
│       │       │       │
│       │       │       ├── 📁 editor/
│       │       │       │   ├── EditorScreen.kt       # 全屏编辑 + AI 流式对话框
│       │       │       │   ├── EditorViewModel.kt    # 保存/加载 + AI 流式
│       │       │       │   └── EditorUiState.kt      # 编辑器 UI 状态
│       │       │       │
│       │       │       ├── 📁 search/
│       │       │       │   ├── SearchScreen.kt       # 搜索输入 + 结果列表
│       │       │       │   ├── SearchViewModel.kt    # 搜索状态
│       │       │       │   └── SearchUiState.kt      # 搜索 UI 状态
│       │       │       │
│       │       │       ├── 📁 import/
│       │       │       │   ├── ImportMainScreen.kt   # 导入主页（文件/剪贴板/手动）
│       │       │       │   ├── ImportSplitOptions.kt # 拆分选项 UI
│       │       │       │   ├── ImportFilePickerDialog.kt
│       │       │       │   ├── ImportTextInputDialog.kt
│       │       │       │   ├── ImportViewModel.kt    # 导入编排 + AI 自动命名
│       │       │       │   └── ImportUiState.kt
│       │       │       │
│       │       │       ├── 📁 settings/
│       │       │       │   ├── SettingsScreen.kt     # 设置主页
│       │       │       │   ├── SettingsViewModel.kt  # 设置状态
│       │       │       │   ├── BackupRestoreScreen.kt
│       │       │       │   ├── BackupRestoreViewModel.kt
│       │       │       │   ├── BatchExportScreen.kt
│       │       │       │   └── BatchExportViewModel.kt
│       │       │       │
│       │       │       ├── 📁 ai_chat/
│       │       │       │   ├── AiChatScreen.kt       # 聊天气泡
│       │       │       │   └── AiChatViewModel.kt    # 会话 + RAG 查询
│       │       │       │
│       │       │       └── 📁 export/
│       │       │           ├── ExportViewModel.kt
│       │       │           └── ExportUiState.kt
│       │       │
│       │       └── 📁 util/
│       │           ├── AnimationConstants.kt  # iOS 弹簧常数 / 卡片堆叠参数
│       │           └── DateUtils.kt           # 时间戳格式化
│       │
│       ├── 📁 res/                          # ── 资源 ──
│       │   ├── drawable/                    # SVG / XML 矢量图
│       │   ├── mipmap-*/                    # 应用图标
│       │   ├── values/                      # 默认字符串 + 颜色 + 主题 + 尺寸
│       │   ├── values-en-rUS/               # 英文（美国）
│       │   ├── values-zh-rCN/               # 简体中文
│       │   ├── values-zh-rTW/               # 繁体中文
│       │   ├── values-ja-rJP/               # 日语
│       │   ├── values-ko-rKR/               # 韩语
│       │   ├── values-night/                # 深色主题覆盖
│       │   ├── layout/                      # Widget 布局
│       │   └── xml/                         # Widget 信息 / 快捷键 / 备份规则
│       │
│       └── 📁 test/                         # ── 测试 ──
│           ├── data/repository/             # 仓库单元测试
│           ├── domain/service/              # 导入/拆分引擎测试
│           ├── ui/navigation/               # 导航路由测试
│           ├── ui/screen/*/                 # ViewModel 测试
│           └── ui/theme/                    # 主题 Token 测试
│
├── 📁 docs/                                 # ── 文档 ──
│   └── PROJECT_SUMMARY.md                   # 英文项目总结
│
├── 📄 CHANGELOG.md                          # 变更日志
├── 📄 TECHNICAL_DOCS.md                     # 中文技术文档
├── 📄 CODE_REVIEW_CHECKLIST.md              # 验证清单
├── 📄 INTERNATIONALIZATION_GUIDE.md          # 国际化指南
├── 📄 PROGUARD_RULES.md                     # 混淆规则参考
├── 📄 WIDGET_DEVELOPMENT.md                 # Widget 开发指南
├── 📄 README.md                             # 本文档
├── 📄 LICENSE                               # MIT 协议
│
└── 📁 scripts/
    └── ci-build.sh                          # CI 构建脚本
```

---

## 💾 数据层详解

### Room 数据库架构

```
┌─────────────────────┐       ┌────────────────────────┐
│  NotebookEntity     │       │  PageEntity             │
├─────────────────────┤       ├────────────────────────┤
│ id: Long (PK)       │──┐    │ id: Long (PK)           │
│ name: String        │  │    │ notebookId: Long (FK)   │◄──┐
│ coverColor: Int     │  └───►│ title: String           │   │
│ coverImage: String? │       │ fileName: String        │   │
│ sortOrder: Int      │       │ sortOrder: Int          │   │
│ pageCount: Int      │       │ wordCount: Int          │   │
│ createdAt: Long     │       │ tagIds: String          │   │
│ updatedAt: Long     │       │ vectorId: String?       │   │
└─────────────────────┘       │ createdAt: Long         │   │
                              │ updatedAt: Long         │   │
                              └────────────────────────┘   │
                                                           │
┌─────────────────────┐       ┌────────────────────────┐   │
│  SettingEntity      │       │  TagEntity              │   │
├─────────────────────┤       ├────────────────────────┤   │
│ key: String (PK)    │       │ id: Long (PK)           │   │
│ value: String       │       │ name: String            │   │
│ updatedAt: Long     │       │ pageIds: String         │───┘
└─────────────────────┘       └────────────────────────┘
```

### PageDao 关键查询

```kotlin
// 按笔记本获取页面（已排序）
@Query("SELECT * FROM PageEntity WHERE notebookId = :notebookId ORDER BY sortOrder ASC")
fun getPagesByNotebook(notebookId: Long): Flow<List<PageEntity>>

// 页面搜索（标题 + 标签）
@Query("SELECT * FROM PageEntity WHERE title LIKE '%' || :query || '%' ORDER BY sortOrder ASC")
fun searchByTitle(query: String): Flow<List<PageEntity>>

// 交换排序（页面上移/下移）
@Transaction
@Query("UPDATE PageEntity SET sortOrder = CASE " +
       "WHEN id = :id1 THEN (SELECT sortOrder FROM PageEntity WHERE id = :id2) " +
       "WHEN id = :id2 THEN (SELECT sortOrder FROM PageEntity WHERE id = :id1) " +
       "ELSE sortOrder END " +
       "WHERE id IN (:id1, :id2)")
suspend fun swapSortOrder(id1: Long, id2: Long)

// 移动到其他笔记本
@Query("UPDATE PageEntity SET notebookId = :targetNotebookId WHERE id = :pageId")
suspend fun moveToNotebook(pageId: Long, targetNotebookId: Long)
```

### 文件存储策略

```kotlin
class FileStorageManager(private val context: Context) {
    private val contentDir = File(context.filesDir, "content")

    // 文件命名 UUID
    fun generateFileName(): String = "${UUID.randomUUID()}.txt"

    // 写入正文
    suspend fun writeContent(fileName: String, content: String) {
        withContext(Dispatchers.IO) {
            contentDir.resolve(fileName).writeText(content, Charsets.UTF_8)
        }
    }

    // 读取正文
    suspend fun readContent(fileName: String): String {
        return withContext(Dispatchers.IO) {
            contentDir.resolve(fileName).readText(Charsets.UTF_8)
        }
    }
}
```

### 本地向量存储（RAG）

```kotlin
class LocalVectorStore {
    // TF-IDF 向量化
    // 中文：字符二元组 + 简单分词
    // 英文：单词拆分 + 小写化
    
    fun computeVector(text: String): Map<String, Float>
    fun cosineSimilarity(a: Map<String, Float>, b: Map<String, Float>): Double
    fun search(query: String, documents: List<PageEntity>, topK: Int = 5): List<SearchResult>
}
```

---

## 🎨 UI 层详解

### 主题系统（Theme.kt）

```kotlin
// 暖橙色调色板（亮色）
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFD97757),       // 暖橙
    background = Color(0xFFFAF8F5),    // 暖白
    surface = Color(0xFFFFFDF8),       // 纸白
    onBackground = Color(0xFF2C2C2C),  // 深灰文字
)

// 暖色调深色
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFE8A088),       // 浅暖橙
    background = Color(0xFF1A1814),    // 深炭
    surface = Color(0xFF24211C),       // 深灰表面
    onBackground = Color(0xFFF0EBE3),  // 米白文字
)
```

### 主题模式控制

```kotlin
// 全局主题状态
object DarkModePreference {
    private val _forcedDarkMode = MutableStateFlow<Boolean?>(null)
    // null = 跟随系统, true = 强制深色, false = 强制亮色
    
    fun setForcedDarkMode(value: Boolean?)
    fun setPreference(followSystem: Boolean)  // 旧接口兼容
}

object ReducedMotionPreference {
    private val _reducedMotion = MutableStateFlow(false)
    // true → 动画时长归零
    
    fun motionMillis(default: Int): Int
}

object FontSizePreference {
    private val _fontSizeSp = MutableStateFlow(16f)
    // 范围 12f ~ 28f
}
```

### NotebookCoverCard（组合卡片）

```kotlin
// 复合 UI：物理活页本封面风格
// ┌──────────────┐
// │ ██           │  ← 彩色书脊 + 环孔
// │ ██  标题     │
// │ ██           │
// │ ██  5 pages  │  ← 页数
// │ ██  ⋮        │  ← 更多按钮
// │ ██ ≡ 纸张边缘 │  ← 暗示纸张堆叠
// └──────────────┘

@Composable
fun NotebookCoverCard(
    name: String,           // 笔记本名称
    coverColor: Int,        // 封面颜色 ARGB
    pageCount: Int,         // 页数
    onOpen: () -> Unit,     // 点击打开
    onMore: () -> Unit,     // 更多菜单
)
```

### iOS 卡片堆叠实现（NotebookScreen）

```kotlin
// HorizontalPager + Spring 动画
HorizontalPager(
    state = pagerState,
    flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = spring(
            dampingRatio = 0.8f,  // iOS 弹簧阻尼
            stiffness = 300f      // iOS 弹簧刚度
        )
    )
) { page ->
    Card(
        modifier = Modifier.graphicsLayer {
            // 非当前页的变换
            val pageOffset = (page - currentPage).coerceIn(-2f, 2f)
            scaleX = (1f - abs(pageOffset) * 0.06f).coerceAtLeast(0.88f)
            scaleY = (1f - abs(pageOffset) * 0.06f).coerceAtLeast(0.88f)
            translationX = pageOffset * 32.dp.toPx()
            rotationZ = pageOffset * 3f
            alpha = (1f - abs(pageOffset) * 0.15f).coerceAtLeast(0.7f)
        }
    ) {
        // 页面标题 / 预览内容 / 页脚
    }
}
```

---

## 🤖 AI 模块详解

### SSE 流式输出（AiService.kt）

```
请求:
POST /chat/completions
{
  "model": "deepseek-v4-flash",
  "messages": [...],
  "stream": true
}

响应 (SSE):
data: {"choices":[{"delta":{"content":"正"},"finish_reason":null}]}
data: {"choices":[{"delta":{"content":"在"},"finish_reason":null}]}
data: {"choices":[{"delta":{"content":"生"},"finish_reason":null}]}
data: {"choices":[{"delta":{"content":"成"},"finish_reason":null}]}
data: {"choices":[{"delta":{},"finish_reason":"stop"}]}
data: [DONE]
```

```kotlin
// 流式调用接口
interface AiService {
    suspend fun chat(
        messages: List<Message>,
        model: String = DEFAULT_AI_MODEL
    ): String  // 非流式

    suspend fun chatStream(
        messages: List<Message>,
        model: String = DEFAULT_AI_MODEL,
        onChunk: suspend (String) -> Unit  // 逐块回调
    ): String  // 返回完整内容
}
```

### AI 操作流程（EditorViewModel）

```
用户点击"续写"
    │
    ▼
EditorViewModel.performAiActionStreaming(action, content)
    │
    ├── 构建 system prompt（根据 action 类型）
    │   ├── "continue"  → "Continue writing from where it left off..."
    │   ├── "rewrite"   → "Rewrite the following text..."
    │   ├── "summarize" → "Summarize the following text..."
    │   └── "polish"    → "Polish and improve the following text..."
    │
    ├── 调用 AiService.chatStream(messages, onChunk)
    │       │
    │       ▼ SSE line-by-line 解析
    │   onChunk("正") → aiStreamContent.emit("正")
    │   onChunk("在") → aiStreamContent.emit("正在")
    │   onChunk("生") → aiStreamContent.emit("正在生")
    │   onChunk("成") → aiStreamContent.emit("正在生成")
    │       ...
    │
    ├── 流式 UI：EditorScreen 实时渲染打字机效果
    │
    ├── 用户操作：
    │   ├── Stop       → cancelAiAction() → 取消协程
    │   ├── Apply      → applyStreamResult() → 替换内容
    │   └── Discard    → discardStreamResult() → 清空缓存
    │
    └── 自动命名 (ImportViewModel.autoGenerateNames())
        ├── 导入完毕后触发
        ├── 对每个页面调用 AI 生成标题
        └── 标题为空时回退为 "Untitled"
```

---

## 🎬 动画系统

所有动画参数集中在 `AnimationConstants.kt`：

```kotlin
object AnimationConstants {
    // ── iOS Spring 弹簧曲线 ──
    const val SPRING_STIFFNESS = 300f       // iOS 标准弹簧刚度
    const val SPRING_DAMPING = 7f           // iOS 标准阻尼
    const val SPRING_STIFFNESS_LOW = 200f   // 低刚度（慢弹）
    const val SPRING_DAMPING_LOW = 5f       // 低阻尼（多弹）

    // ── 页面转场 (ms) ──
    const val NAVIGATION_ENTER_DURATION = 400
    const val NAVIGATION_EXIT_DURATION = 350
    const val NAVIGATION_POP_ENTER_DURATION = 300
    const val NAVIGATION_POP_EXIT_DURATION = 400

    // ── 卡片堆叠变换（每层递进值）──
    const val CARD_STACK_SCALE_FACTOR = 0.06f   // 6% 缩小
    const val CARD_STACK_OFFSET_DP = 32f         // 32dp 右移
    const val CARD_STACK_ROTATION = 3f           // 3° 旋转
    const val CARD_STACK_ALPHA_STEP = 0.15f      // alpha -0.15

    // ── 通用时长 ──
    const val FADE_DURATION = 250
    const val MICRO_DURATION = 150
    const val SHORT_MOTION_MS = 180
    const val LONG_MOTION_MS = 400
    const val PROGRESS_ANIMATION_DURATION = 600
}
```

### 设计 Token

```kotlin
object LooseleafTokens {
    // 间距
    val contentSpacing = 16.dp
    val screenPadding = 20.dp
    val sectionSpacing = 24.dp
    val compactSpacing = 8.dp

    // 圆角
    val smallCorner = 6.dp
    val mediumCorner = 10.dp
    val largeCorner = 14.dp

    // 卡片
    val cardElevation = 2.dp
}
```

---

## 🌐 国际化

### 字符串资源管理

所有 UI 文字必须放在 `strings.xml`，**零硬编码**。屏幕中引用方式：

```kotlin
// ✅ 正确
Text(text = stringResource(R.string.home_create_notebook))

// ❌ 错误
Text(text = "New Notebook")
```

### 添加新语言

1. 复制 `values/strings.xml` 到 `values-{locale}/strings.xml`
2. 翻译所有 `<string>` 标签内容
3. 保持 `<string name="...">` 的 name 属性不变

### 已支持语言

| 目录 | 语言 | 条目数 |
|------|------|--------|
| `values/` | 简体中文（默认） | 177 |
| `values-en-rUS/` | 英文（美国） | 177 |
| `values-zh-rTW/` | 繁体中文 | 177 |
| `values-ja-rJP/` | 日语 | 177 |
| `values-ko-rKR/` | 韩语 | 177 |

---

## 🚀 快速开始

### 环境要求

| 工具 | 最低版本 | 推荐版本 |
|------|---------|---------|
| JDK | 17 | Amazon Corretto 21 |
| Android Studio | Hedgehog (2023.1.1) | Ladybug (2024.2+) |
| Android SDK | 33 | 34 |
| Gradle | 8.9 | 8.9 |

### 第一步：克隆

```bash
git clone git@github.com:zy839971925-zyy/Looseleaf.git
cd Looseleaf
```

### 第二步：打开项目

用 Android Studio 打开 `Looseleaf/` 目录，等待 Gradle sync 完成。

### 第三步：配置本地 SDK

确认 `local.properties` 文件包含 SDK 路径：

```properties
sdk.dir=C\:\\Users\\你的用户名\\AppData\\Local\\Android\\Sdk
```

### 第四步：运行

```bash
# Debug 构建
./gradlew assembleDebug

# 安装到设备
adb install app/build/outputs/apk/debug/Looseleaf-v1.0.2-beta-debug.apk
```

### 第五步（可选）：配置 AI

Settings → AI Settings：
- **API Key**: 你的 DeepSeek API 密钥
- **Base URL**: `https://api.deepseek.com/v1`
- **Model**: `deepseek-v4-flash`（快速）或 `deepseek-v4-pro`（高质量）

---

## 📦 构建与发布

### Debug 构建

```bash
./gradlew assembleDebug
# 输出: app/build/outputs/apk/debug/Looseleaf-v1.0.2-beta-debug.apk
```

### Release 构建

Release 构建需要外部签名，不会提交到代码库。

```bash
# 构建前设置签名
export LOOSELEAF_STORE_FILE=/path/to/your/keystore.jks
export LOOSELEAF_STORE_PASSWORD=your_store_password
export LOOSELEAF_KEY_ALIAS=your_key_alias
export LOOSELEAF_KEY_PASSWORD=your_key_password

./gradlew assembleRelease
# 输出: app/build/outputs/apk/release/Looseleaf-v1.0.2-beta-release.apk
```

或者在 `~/.gradle/gradle.properties` 中设置（**不要提交到 Git**）：

```properties
LOOSELEAF_STORE_FILE=/path/to/keystore.jks
LOOSELEAF_STORE_PASSWORD=your_store_password
LOOSELEAF_KEY_ALIAS=your_key_alias
LOOSELEAF_KEY_PASSWORD=your_key_password
```

### 验证 APK

```bash
# 检查签名
apksigner verify --verbose --print-certs app/build/outputs/apk/release/Looseleaf-*-release.apk

# 检查对齐
zipalign -c -p -v 4 app/build/outputs/apk/release/Looseleaf-*-release.apk

# 检查包信息
aapt dump badging app/build/outputs/apk/release/Looseleaf-*-release.apk

# SHA-256 校验
sha256sum app/build/outputs/apk/release/Looseleaf-*-release.apk
```

### 运行测试

```bash
# 所有单元测试
./gradlew test

# 特定模块
./gradlew test --tests "com.looseleaf.ui.screen.home.HomeViewModelTest"

# Lint 检查
./gradlew lint
```

### 清理构建

```bash
./gradlew clean
# 如需完全清理（包括 Gradle 缓存）：
rm -rf .gradle/ .kotlin/ app/build/
```

---

## 🎨 设计规范

### 色彩系统

| Token | 亮色 | 深色 | 用途 |
|-------|------|------|------|
| `primary` | `#D97757` (暖橙) | `#E8A088` | 主色 - 按钮 / 选中态 |
| `onPrimary` | `#FFFFFF` | `#2C2C2C` | 主色上文字 |
| `primaryContainer` | `#FFE8DD` | `#4D2A1C` | 主色容器 |
| `background` | `#FAF8F5` (暖白) | `#1A1814` (深炭) | 页面背景 |
| `surface` | `#FFFDF8` (纸白) | `#24211C` | 卡片表面 |
| `onBackground` | `#2C2C2C` | `#F0EBE3` | 正文文字 |
| `onSurface` | `#2C2C2C` | `#F0EBE3` | 卡片文字 |
| `surfaceVariant` | `#F5F0E8` | `#2E2A24` | 变体表面 |
| `outline` | `#E0D8CC` | `#5A554A` | 边框 |

### 间距标尺

| Token | 值 | 用途 |
|-------|-----|------|
| `compactSpacing` | 8dp | 紧凑间距 |
| `contentSpacing` | 16dp | 内容间距 |
| `sectionSpacing` | 24dp | 区块间距 |
| `screenPadding` | 20dp | 屏幕边距 |
| `cardElevation` | 2dp | 卡片阴影 |

### 圆角标尺

| Token | 值 | 用途 |
|-------|-----|------|
| `smallCorner` | 6dp | 小元素（标签/按钮） |
| `mediumCorner` | 10dp | 卡片 |
| `largeCorner` | 14dp | 大卡片 / 对话框 |

### 字体标尺

| Style | Size | Weight | Line Height |
|-------|------|--------|-------------|
| `headlineLarge` | 28sp | SemiBold (600) | 36sp |
| `headlineMedium` | 24sp | SemiBold (600) | 32sp |
| `headlineSmall` | 20sp | Medium (500) | 28sp |
| `titleLarge` | 22sp | SemiBold (600) | 28sp |
| `titleMedium` | 16sp | Medium (500) | 24sp |
| `titleSmall` | 14sp | Medium (500) | 20sp |
| `bodyLarge` | 16sp | Normal (400) | 24sp |
| `bodyMedium` | 14sp | Normal (400) | 20sp |
| `bodySmall` | 12sp | Normal (400) | 16sp |
| `labelLarge` | 14sp | Medium (500) | 20sp |
| `labelMedium` | 12sp | Medium (500) | 16sp |

所有 Style `letterSpacing = 0.sp`

---

## 🔨 常见开发任务

### 添加新屏幕

1. 在 `ui/screen/` 下创建文件夹（如 `my_feature/`）
2. 创建 `MyFeatureScreen.kt`、`MyFeatureViewModel.kt`、`MyFeatureUiState.kt`
3. 在 `NavGraph.kt` 的 `Route` sealed class 添加路由
4. 在 `MainNavGraph` composable 添加 `composable()` 块
5. 添加 R.string 资源
6. 添加 ViewModel 单元测试

### 添加 Room 实体

1. 在 `data/entity/` 创建实体类
2. 在 `AppDatabase.kt` 的 `entities` 数组添加
3. 在 `data/dao/` 创建 DAO 接口
4. 更新数据库版本（或使用 `fallbackToDestructiveMigration()`）

### 添加新 AI 模型

1. 在 `AiService.kt` 修改 `DEFAULT_AI_MODEL` 常量
2. 在 `SettingsViewModel.kt` 的 `MODELS` 列表添加
3. 在 `SettingsScreen.kt` 确保下拉菜单包含新模型
4. 在对应的 `strings.xml` 添加模型显示名

### 添加新语言

1. 复制 `res/values/strings.xml` → `res/values-{locale}/strings.xml`
2. 翻译全部字符串
3. 验证无遗漏（对比 key 数量）

### 修改主题色

1. 修改 `Theme.kt` 中的 `LightColorScheme` / `DarkColorScheme`
2. 验证对比度（文字可读性）
3. 更新 `README.md` 和 `TECHNICAL_DOCS.md` 中的色值表

---

## 🤝 贡献指南

### 开发流程

1. Fork 本仓库
2. 创建特性分支：`git checkout -b feature/my-feature`
3. 提交更改：`git commit -am 'feat: add my feature'`
4. 推送：`git push origin feature/my-feature`
5. 创建 Pull Request

### 代码规范

| 规范 | 要求 |
|------|------|
| 语言 | Kotlin，遵循官方编码规范 |
| UI 字符串 | 全部使用 `strings.xml`，零硬编码 |
| 命名 | 驼峰命名，Composable 函数大驼峰 |
| 状态管理 | ViewModel + StateFlow，避免 mutable state 泄漏 |
| 异步 | 使用 Coroutines + Flow，避免 `runBlocking` |
| 主题 | 使用 MaterialTheme 和 LooseleafTokens，避免硬编码 dp/color |
| 测试 | ViewModel + Repository 应有单元测试 |

### 提交信息格式

```
类型: 简短描述

- 详细说明（可选）
- 引用 Issue: #123
```

类型前缀：
- `feat:` 新功能
- `fix:` 修复
- `docs:` 文档
- `refactor:` 重构
- `test:` 测试
- `chore:` 构建/工具

### Pull Request 要求

- [ ] 通过所有单元测试
- [ ] 新功能附带测试
- [ ] 所有 UI 字符串已国际化
- [ ] 代码通过 lint 检查
- [ ] CHANGELOG 已更新

---

## 📄 开源协议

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

---

> 如果这个项目对你有帮助，欢迎 ⭐ Star / 🍴 Fork / 🤝 PR！  
> 有任何问题或建议，请 [提交 Issue](https://github.com/zy839971925-zyy/Looseleaf/issues)。
