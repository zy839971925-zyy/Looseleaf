# Looseleaf Widget Development Guide

## Overview

Looseleaf 的桌面小组件显示最近笔记标题，并通过两条异步路径更新：

1. `NoteWidgetProvider` 响应系统的 `APPWIDGET_UPDATE`；
2. `WidgetUpdateWorker` 在 WorkManager 后台任务中直接调用同一挂起更新函数。

两条路径都不会在广播接收器主线程上等待 Room。

## `NoteWidgetProvider`

文件：`app/src/main/java/com/looseleaf/ui/widget/NoteWidgetProvider.kt`

`onUpdate()` 使用 `goAsync()` 获取 `PendingResult`，随后在 `Dispatchers.IO` 协程中：

- 通过 `LooseleafApp.awaitServices()` 等待初始化；
- 在 8 秒超时内查询一次 `PageDao.getAllPages()`；
- 使用同一个标题更新全部 widget ID；
- 失败时记录日志并显示应用名作为回退；
- 无论成功或失败，都在 `finally` 中调用 `PendingResult.finish()`；
- `CancellationException` 会继续传播，不会被伪装成正常成功。

```kotlin
override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
) {
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            updateWidgets(context, appWidgetManager, appWidgetIds)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // 记录错误并显示回退标题
        } finally {
            pendingResult.finish()
        }
    }
}
```

## `WidgetUpdateWorker`

文件：`app/src/main/java/com/looseleaf/ui/widget/WidgetUpdateWorker.kt`

Worker 获取当前 provider 的全部 widget ID，直接调用 `NoteWidgetProvider.updateWidgets()`。临时异常返回 `Result.retry()`；任务取消时重新抛出 `CancellationException`。

## Widget 配置

文件：`app/src/main/res/xml/note_widget_info.xml`

- `minWidth`: 250dp
- `minHeight`: 110dp
- `resizeMode`: horizontal/vertical
- `widgetCategory`: home_screen
- `updatePeriodMillis`: 1,800,000ms
- `initialLayout`: `@layout/widget_note`

Android 系统对周期更新有调度限制，30 分钟是请求周期而不是精确执行保证。

## Layout and icon

文件：`app/src/main/res/layout/widget_note.xml`

布局包含独立的 `@drawable/ic_launcher_foreground` 和最多两行的标题。它不会将 adaptive launcher wrapper 当作普通 `ImageView` drawable，避免旧版递归图标资源问题。

## Manifest registration

```xml
<receiver
    android:name=".ui.widget.NoteWidgetProvider"
    android:exported="false">
    <intent-filter>
        <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
    </intent-filter>
    <meta-data
        android:name="android.appwidget.provider"
        android:resource="@xml/note_widget_info" />
</receiver>
```

点击 widget 使用 immutable `PendingIntent` 打开 `HomeActivity`。

## Verification status

静态检查和 release 编译已覆盖异步路径。由于当前机器没有 Android 模拟器或物理设备，添加 widget、系统周期调度、点击跳转和视觉布局仍需在 API 33–36 runtime 上实际验证。
