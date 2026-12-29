package com.zulhanpedia.hardiskquu.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.zulhanpedia.hardiskquu.MainActivity
import com.zulhanpedia.hardiskquu.QuickOverlayActivity
import com.zulhanpedia.hardiskquu.R
import com.zulhanpedia.hardiskquu.data.DiskRepository

class HardiskQuuWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            updateSingleWidget(context, appWidgetManager, id)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, HardiskQuuWidget::class.java)
                val ids = manager.getAppWidgetIds(component)
                ids.forEach { id -> updateSingleWidget(context, manager, id) }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val repo = DiskRepository(context.applicationContext)
            val disks = repo.loadDisks()
            val totalFolders = disks.sumOf { it.folders.size }

            val views = RemoteViews(context.packageName, R.layout.widget_hardiskquu)
            views.setTextViewText(
                R.id.widget_stats,
                "${disks.size} hardisk · $totalFolders folder"
            )

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                putExtra("extra_tab", "CATALOG")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            views.setOnClickPendingIntent(
                R.id.widget_header,
                PendingIntent.getActivity(context, 100, openAppIntent, flags)
            )

            val searchIntent = Intent(context, QuickOverlayActivity::class.java).apply {
                putExtra("extra_mode", "search")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_search,
                PendingIntent.getActivity(context, 101, searchIntent, flags)
            )

            val addIntent = Intent(context, QuickOverlayActivity::class.java).apply {
                putExtra("extra_mode", "add")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_add,
                PendingIntent.getActivity(context, 102, addIntent, flags)
            )

            val scanIntent = Intent(context, MainActivity::class.java).apply {
                putExtra("extra_tab", "SCAN")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_scan,
                PendingIntent.getActivity(context, 103, scanIntent, flags)
            )

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
