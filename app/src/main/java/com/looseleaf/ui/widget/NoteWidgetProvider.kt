package com.looseleaf.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.looseleaf.LooseleafApp
import com.looseleaf.R
import com.looseleaf.ui.screen.home.HomeActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * 桌面笔记小组件
 * 显示最新笔记标题，点击跳转到主页
 */
class NoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e(TAG, "Widget update failed", error)
                updateWidgetsWithTitle(
                    context,
                    appWidgetManager,
                    appWidgetIds,
                    context.getString(R.string.app_name)
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "NoteWidgetProvider"
        private const val WIDGET_UPDATE_TIMEOUT_MS = 8_000L

        suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val application = context.applicationContext as LooseleafApp
            val title = withTimeout(WIDGET_UPDATE_TIMEOUT_MS) {
                val services = application.awaitServices()
                services.database.pageDao().getAllPages().firstOrNull()?.title
            }.orEmpty().ifBlank { context.getString(R.string.app_name) }

            updateWidgetsWithTitle(context, appWidgetManager, appWidgetIds, title)
        }

        private fun updateWidgetsWithTitle(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            title: String
        ) {
            appWidgetManager.updateAppWidget(
                appWidgetIds,
                createRemoteViews(context, title)
            )
        }

        private fun createRemoteViews(context: Context, title: String): RemoteViews {
            return RemoteViews(context.packageName, R.layout.widget_note).apply {
                setTextViewText(R.id.widget_title, title)

                val intent = Intent(context, HomeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_container, pendingIntent)
            }
        }
    }
}
