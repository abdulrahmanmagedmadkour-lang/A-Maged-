package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.util.HijriCalendarUtils

/**
 * ودجت الشاشة الرئيسية يعرض التاريخ الهجري اليوم وفتح سريع لتطبيق الخطيب الذكي.
 */
class KhatibAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val hijri = HijriCalendarUtils.getToday()
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_khatib).apply {
                setTextViewText(R.id.widget_hijri_date, hijri.formattedAr)
                setTextViewText(R.id.widget_hint, "${hijri.gregorianFormattedAr} • افتح المنبر")
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
