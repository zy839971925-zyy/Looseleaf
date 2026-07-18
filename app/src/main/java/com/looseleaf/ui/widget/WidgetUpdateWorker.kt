package com.looseleaf.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException

/**
 * Widget 后台更新 Worker
 * 定期刷新小组件内容
 */
class WidgetUpdateWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val appWidgetManager = AppWidgetManager.getInstance(applicationContext)
            val provider = ComponentName(applicationContext, NoteWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(provider)
            if (appWidgetIds.isNotEmpty()) {
                NoteWidgetProvider.updateWidgets(
                    applicationContext,
                    appWidgetManager,
                    appWidgetIds
                )
            }
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
