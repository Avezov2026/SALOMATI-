package com.sakhovat.pharmacy.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.sakhovat.pharmacy.MainActivity
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.util.EmergencyDialer

/**
 * Виджет «SALOMATI AI • Первая помощь» на главном экране телефона.
 *
 * Две кнопки:
 *  - открыть экран первой помощи внутри приложения;
 *  - сразу открыть номеронабиратель с номером 103.
 */
class FirstAidWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, buildViews(context))
        }
    }

    private fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.first_aid_widget)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("screen", "first_aid")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val openPendingIntent = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callIntent = EmergencyDialer.dialIntent().apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        val callPendingIntent = PendingIntent.getActivity(
            context,
            101,
            callIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_open, openPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_call, callPendingIntent)

        return views
    }
}
