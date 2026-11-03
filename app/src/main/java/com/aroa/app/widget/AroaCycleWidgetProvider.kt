package com.aroa.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class AroaCycleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        AroaWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_ALL_WIDGETS) {
            AroaWidgetUpdater.updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_UPDATE_ALL_WIDGETS = "com.aroa.app.ACTION_UPDATE_ALL_WIDGETS"
    }
}
