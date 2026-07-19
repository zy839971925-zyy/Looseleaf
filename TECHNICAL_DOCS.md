# Looseleaf 项目技术文档

## 1. 项目概述

**Looseleaf** 是一款基于 Android 原生开发的活页本形态笔记/知识库应用。采用 Kotlin + Jetpack Compose 技术栈，遵循单 Activity + MVVM 架构模式。UI 灵感来源于 Claude Design 设计语言，动画对标 iOS 原生标准。

### 1.1 技术规格

| 项目 | 规格 |
|------|------|
| 最低 API 级别 | Android 13 (API 33) |
| 目标 API 级别 | Android 14 (API 34) |
| 编译 SDK | 34 |
| 语言 | Kotlin 2.0.20 |
| JVM 目标 | Java 17 |
| UI 框架 | Jetpack Compose (BOM 2024.09.00) |
| 架构模式 | 单 Activity + MVVM |
| 数据库 | Room 2.6.1 |
| 异步 | Kotlin Coroutines 1.8.1 + Flow |
| 网络 | OkHttp 4.12.0 + Retrofit 2.11.0 |
| 导航 | Navigation Compose 2.8.4 |
| 构建工具 | Gradle 8.9, AGP 8.7.0 |
| 开源协议 | MIT |

### 1.2 版本历史

| 版本 | 版本代码 | 说明 |
|------|----------|------|
| 1.0.0 | 1 | 初始正式版：数据访问、导入拆分、AI集成、搜索、导出、备份 |
| 1.0.1 | 2 | 启动修复与导航 Bug 确认 |
| 1.0.2-beta | 4 | 完整 PRD Beta 迭代（见 §1.3） |
| 1.0.3-beta | 5 | 连续堆叠卡片浏览器（见 §1.4） |

### 1.3 v1.0.2-beta 新增内容

- Claude Design 暖橙色主题（亮色/深色）
- iOS 卡片堆叠交互（HorizontalPager + Spring 动画 + 底部进度条）
- 主页底部导航栏（搜索 + 设置）
- 长按活页本封面弹出上下文菜单（重命名/改色/调整排序/导出/删除）
- DeepSeek 模型升级至 deepseek-v4-flash / deepseek-v4-pro
- AI 流式输出（SSE）带停止/应用/丢弃控制
- AI 导入后自动命名
- 页面排序（上移/下移）、移动到其他笔记本
- 页面重命名、删除、标题中显示页码
- 启动修复：异步状态机、SplashScreen 合规、Widget goAsync、自适应图标修复
- 外部签名驱动的 Release 流水线

### 1.4 v1.0.3-beta 新增内容

- **连续堆叠卡片浏览器**：`LazyRow` + `SnapFlingBehavior(SnapPosition.Center)` 替换 `HorizontalPager`
- 连续距离驱动变换（scale/alpha/translationX/rotationZ/zIndex），~3 卡同屏
- 松手居中吸附 + 滑块拖动跳转
- `StackedPageBrowser.kt` 独立模块，与 `NotebookScreen` 回调解耦
- 按 `Page.id` 稳定选中身份，重排/刷新/删除后不丢焦点
- Reduced Motion 无障碍适配
- 编译/测试夹具修复：`FontWeight` 导入、`InMemoryPageDao` 补充 `swapSortOrder`/`moveToNotebook`、`ImportViewModelTest` 补全参数、`SettingsViewModelTest` 去重导入

---

## 2. 项目结构

```
Looseleaf/
├── build.gradle                                  # 根构建配置（统一版本号）
├── settings.gradle                               # 项目设置
├── gradle.properties                             # Gradle 属性（无签名信息）
├── gradlew / gradlew.bat                         # Gradle Wrapper
├── gradle/wrapper/
│   ├── gradle-wrapper.properties
│   └── gradle-wrapper.jar
├── app/
│   ├── build.gradle                              # 应用级构建配置
│   ├── proguard-rules.pro                        # ProGuard/R8 混淆规则
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/looseleaf/
│           ├── LooseleafApp.kt                   # Application 入口
│           ├── AppInitialization.kt              # 初始化状态机
│           ├── data/
│           │   ├── dao/                          # Room DAO
│           │   ├── database/                     # Room 数据库
│           │   ├── entity/                       # 实体
│           │   ├── repository/                   # 仓库
│           │   ├── storage/                      # 文件存储
│           │   └── vector/                       # 向量存储 (RAG)
│           ├── domain/
│           │   ├── model/                        # 领域模型
│           │   └── service/                      # 业务服务
│           ├── ui/
│           │   ├── theme/                        # 主题
│           │   ├── navigation/                   # 导航路由
│           │   ├── component/                    # 复用组件
│           │   ├── screen/                       # 屏幕
│           │   └── widget/                       # 主屏幕 Widget
│           └── util/                             # 工具类
├── docs/                                         # 文档
├── CHANGELOG.md
├── CODE_REVIEW_CHECKLIST.md
├── INTERNATIONALIZATION_GUIDE.md
├── PROGUARD_RULES.md
├── README.md
├── TECHNICAL_DOCS.md
├── LICENSE
└── WIDGET_DEVELOPMENT.md
```

---

## 3. 数据层设计

### 3.1 Room 数据库架构

```
┌──────────────┐       ┌──────────────┐      ┌─────────┐
│ Notebook     │───────│ Page          │      │ Tag     │
│ (活页本)     │       │ (活页纸)      │      │ (标签)  │
├──────────────┤       ├──────────────┤      ├─────────┤
│ id (PK)      │       │ id (PK)      │      │ id (PK) │
│ name         │       │ notebookId   │      │ pageId  │
│ coverColor   │       │ title        │      │ name    │
│ coverImage   │       │ fileName     │      └─────────┘
│ sortOrder    │       │ sortOrder    │
│ pageCount    │       │ wordCount    │
│ createdAt    │       │ tagIds       │
│ updatedAt    │       │ vectorId     │
└──────────────┘       │ createdAt    │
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
- **正文内容** → `/data/data/com.looseleaf/files/content/{uuid}.txt`（UTF-8）
- **备份目录** → `/data/data/com.looseleaf/files/backups/`
- **图片封面** → 通过 Coil 异步加载 URI

### 3.3 向量存储（RAG）

`LocalVectorStore` 提供本地 TF-IDF 向量索引：

- 中文分词（字符二元组 + 词元）
- 余弦相似度检索
- 增量索引构建
- 嵌入 ID 存储于 `PageEntity.vectorId`

### 3.4 DAO 操作扩展（v1.0.2-beta）

`PageDao` 新增：

| 方法 | SQL | 用途 |
|------|-----|------|
| `swapSortOrder(id1, id2)` | `UPDATE Page SET sortOrder = CASE...` | 页面上移/下移 |
| `moveToNotebook(pageId, targetNotebookId)` | `UPDATE Page SET notebookId = ?` | 移动到其他笔记本 |

---

## 4. 核心算法

### 4.1 内容拆分引擎

| 拆分策略 | 行为 | 默认阈值 |
|----------|------|----------|
| `NONE` | 全文作为单页 | — |
| `EMPTY_LINES` | 连续 N 个空白行 → 分隔 | 阈值配置（默认 3） |
| `CHAPTERS` | 检测章节标记 | Markdown 标题 + 中文章节标题 |
| `BOTH` | 组合拆分 | 同时使用两种策略 |
| 去重 | 段落级指纹去重 | MD5 内容哈希 |

### 4.2 搜索优先级

```
1. 标题精确匹配 (Page.title LIKE '%query%')
2. 标签模糊匹配 (Tag.name LIKE '%query%')
3. 全文搜索 (Page.fileName → 读取后正则匹配)
4. 结果按 sortOrder 排序
```

### 4.3 AI 命名算法

导入完成后自动调用 AI 对每个页面生成标题：

```
请求: Page.content (前 500 字符)
提示: "Generate a concise title (max 8 words) for this text: {content}"
模型: 用户选择的 DeepSeek 模型
回退: "Untitled"
```

---

## 5. UI 架构

### 5.1 导航结构

HomeActivity（单 Activity 入口）
├── 初始化状态机（Initializing / Ready / Failed）
├── LooseleafTheme（Claude Design 配色）
├── MainNavGraph
│   ├── Home → 活页本网格 + 底部导航（搜索 / 设置）
│   ├── Notebook/{notebookId} → iOS 卡片堆叠
│   ├── Editor/{notebookId}/{pageId} → 全屏文字编辑器
│   ├── Search/{mode}/{notebookId} → 全局/笔记本内搜索
│   ├── Settings → AI配置 / 外观 / 导入 / 数据管理
│   ├── AiChat/{notebookId} → AI 知识库问答
│   ├── Import → 文件导入主界面
│   ├── BackupRestore → 备份与恢复
│   ├── BatchExport → 批量导出
│   └── Export/{notebookId} → 单本导出
└── Widget（AppWidgetProvider + WorkManager）

### 5.2 主页（HomeScreen）

- LazyVerticalGrid（2列）活页本封面卡片
- 长按 `combinedClickable` → 弹出式菜单：
  - 重命名、更改封面颜色、自定义封面图、调整排序、导出、删除
- 底部 NavigationBar（`Search` 图标左 / `Settings` 图标右）
- 空状态：减弱透明度提示
- FAB 新建 → 底部 Sheet（新建 / 导入）

### 5.3 活页本内页（NotebookScreen — iOS 卡片堆叠）

- **HorizontalPager** 实现横向滑动切换页面
- 非当前卡片变换（`graphicsLayer`）：
  - 缩放 0.94×、旋转Z 3°、偏移 X 32dp、透明度 0.7
- **Spring fling**：`spring(dampingRatio=0.8f, stiffness=300f)`
- **底部进度条**：`Slider` 可拖动跳转页面
- **页面标题**：显示 "标题 · 页码 / 总数"
- **预览内容**：卡片中央显示前 150 字
- **长按卡片** → 弹出菜单（重命名、删除、上移、下移、移动到）
- **FAB** → 新建 / 导入 / 剪贴板 / AI 选项

### 5.4 全屏编辑器（EditorScreen）

- `BasicTextField` 支持长时间编辑
- **自动保存**：离开时触发保存
- **字数统计**：标题显示 "N words"
- **分享导出**：SAF TXT 导出
- **AI 操作菜单**：
  - 续写 (Continue Writing)
  - 改写 (Rewrite)
  - 总结 (Summarize)
  - 润色 (Polish)
- **流式输出对话框**：
  - SSE 逐字输出带打字机效果
  - Stop / Apply / Discard 控制按钮
- **重命名**：内联文本对话框

### 5.5 搜索（SearchScreen）

- 全局搜索 / 笔记本内搜索
- 最少 2 字符触发
- 支持标题、标签、内容匹配
- `debounce(300ms)` 防抖

### 5.6 设置（SettingsScreen）

| 分区 | 项目 |
|------|------|
| AI 设置 | API Key、Base URL、模型选择（v4 Flash / v4 Pro） |
| 外观 | 主题模式（自动/亮/暗）、减少动画、字号、字体风格 |
| 导入设置 | 默认拆分规则、默认去重、保留 PDF 布局 |
| 数据管理 | 备份/恢复、批量导出、清除缓存 |
| 关于 | 版本号、开源协议、项目仓库 |

---

## 6. AI 集成

### 6.1 DeepSeek API 配置

```
Base URL (默认): https://api.deepseek.com/v1
模型选择:
  - deepseek-v4-flash  (快速经济)
  - deepseek-v4-pro    (高质量)

API 端点:
  - POST /chat/completions         → 对话/生成（支持流式）
  - POST /embeddings               → 向量嵌入
  - Accept: text/event-stream      → SSE 流式输出
```

### 6.2 AI 功能矩阵

| 功能 | 触发方式 | 实现 |
|------|----------|------|
| 自动命名 | 导入后自动 | `chatStream()` → 首个 chunk 作为标题 |
| 知识库问答 | 打开 AI Chat | RAG 检索 + LLM 流式回答 |
| 续写 | 编辑器菜单 | `performAiActionStreaming()` |
| 改写 | 编辑器菜单 | 重写全篇 |
| 总结 | 编辑器菜单 | 摘要生成 |
| 润色 | 编辑器菜单 | 语法/风格优化 |

### 6.3 流式输出架构

```
EditorViewModel.performAiActionStreaming()
  → AiService.chatStream(messages, onChunk)
    → Retrofit SSE (ResponseBody → Source → BufferedSource)
      → line-by-line 解析 "data: {...}"
        → 逐 chunk 发射到 aiStreamContent: StateFlow<String>
          → EditorScreen 实时渲染 (typewriter 效果)
```

---

## 7. 动画系统

所有动画参数定义在 `AnimationConstants.kt`，遵循 iOS 标准：

### 7.1 Spring 弹性曲线

```kotlin
object AnimationConstants {
    const val SPRING_STIFFNESS = 300f    // iOS 标准刚度
    const val SPRING_DAMPING = 7f       // iOS 标准阻尼
}
```

### 7.2 卡片堆叠参数

| 属性 | 非当前卡片 | 说明 |
|------|-----------|------|
| scaleX/Y | 0.94 (94%) | 每层缩放 6% |
| translationX | +32dp | 向右偏移 |
| rotationZ | 3° | 轻微旋转 |
| alpha | 0.7 | 透明度降低 |

### 7.3 转场动画

```kotlin
// Navigation Compose 转场
enterTransition = { slideInHorizontally(animationSpec = spring()) +
                    fadeIn(animationSpec = tween(400)) }
exitTransition = { slideOutHorizontally(animationSpec = spring()) +
                   fadeOut(animationSpec = tween(350)) }
```

---

## 8. 构建与部署

### 8.1 构建命令

```bash
# Debug
./gradlew assembleDebug

# Release（需要外部签名凭据）
./gradlew assembleRelease

# 单元测试
./gradlew test

# Lint
./gradlew lint

# 全量清理
./gradlew clean
```

### 8.2 Release 签名

签名凭据通过外部 Gradle properties 或环境变量传入，绝不提交到代码库：

| 属性 | 环境变量 | 用途 |
|------|----------|------|
| `LOOSELEAF_STORE_FILE` | `LOOSELEAF_STORE_FILE` | 密钥库路径 |
| `LOOSELEAF_STORE_PASSWORD` | `LOOSELEAF_STORE_PASSWORD` | 密钥库密码 |
| `LOOSELEAF_KEY_ALIAS` | `LOOSELEAF_KEY_ALIAS` | 密钥别名 |
| `LOOSELEAF_KEY_PASSWORD` | `LOOSELEAF_KEY_PASSWORD` | 密钥密码 |

四项缺失时 `assembleRelease` 会显式失败。

### 8.3 包体优化

- ProGuard/R8 启用（minifyEnabled = true）
- 仅打包 `armeabi-v7a`, `arm64-v8a`, `x86_64` ABI
- 排除冲突的 META-INF 文件
- 原生库 16 KiB ZIP 对齐

### 8.4 CI 脚本

`scripts/ci-build.sh` 提供了构建脚本模板，包含缓存管理和超时设置。

---

## 9. 国际化（i18n）

支持 5 个语言环境，每语言 177 条字符串资源：

| 语言 | 资源目录 |
|------|----------|
| 简体中文 | `values-zh-rCN/` |
| 繁体中文 | `values-zh-rTW/` |
| 英文（美国） | `values-en-rUS/` |
| 日语 | `values-ja-rJP/` |
| 韩语 | `values-ko-rKR/` |

详见 `INTERNATIONALIZATION_GUIDE.md`。

---

## 10. 性能优化

| 场景 | 策略 |
|------|------|
| 大文本导入 | 独立文件存储，避免 Room 大字段 |
| 页面加载 | 按需读取 + lazy loading |
| 列表性能 | LazyVerticalGrid + LazyColumn |
| 搜索 | debounce(300ms) + Flow 响应式 |
| 内存 | ViewModel 生命周期感知 + Flow 取消 |
| 向量索引 | 按需构建，内存 + 磁盘持久化 |

---

## 11. 安全考虑

- 纯本地存储，无云端同步
- API Key 存储在 Room（明文，建议生产环境使用 EncryptedSharedPreferences）
- 文件存储在应用私有目录
- 备份文件不含 AI API Key
- 无自动网络上传逻辑
- Widget 接收器设为 `exported="false"`

---

## 12. 已知限制

| 领域 | 限制 |
|------|------|
| 设备测试 | 无模拟器/真机环境；安装与启动未在设备上验证 |
| 数据库迁移 | 仅 `fallbackToDestructiveMigration()`，升级会丢失数据 |
| AI 配置 | API Key 明文存储；建议集成 Android Keystore |
| 向量嵌入 | 本地仅存 ID，依赖服务端检索 |
| 字体资源 | `fonts.xml` 引用的自定义字体文件不在仓库中 |
| 多窗口 | 未显式处理可折叠设备/分屏 |
| 无障碍 | 部分 `contentDescription` 不完整 |
| 单元测试 | ContentSplitEngineTest 存在 7 个已知失败用例 |
