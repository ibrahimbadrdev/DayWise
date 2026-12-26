package com.example.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coalesces rapid in-app mutations (e.g., tapping several habits in a row) into a single
 * background Glance widget refresh so UI interactions never stall waiting on RemoteViews IPC.
 */
object DayWiseWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pendingJob: Job? = null

    fun scheduleUpdate(context: Context, delayMs: Long = 220L) {
        val appContext = context.applicationContext
        synchronized(this) {
            pendingJob?.cancel()
            pendingJob = scope.launch {
                delay(delayMs)
                runCatching {
                    DayWiseGlanceWidget().updateAll(appContext)
                }
            }
        }
    }

    suspend fun updateAll(context: Context) {
        runCatching {
            DayWiseGlanceWidget().updateAll(context.applicationContext)
        }
    }
}
