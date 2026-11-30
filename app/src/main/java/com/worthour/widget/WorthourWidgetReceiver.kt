package com.worthour.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WorthourWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = WorthourWidget()

    companion object {
        fun updateWidgets(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    WorthourWidget().updateAll(context)
                } catch (e: Exception) {
                    // Do not fail DB/UI operations if widget refresh fails
                }
            }
        }
    }
}
