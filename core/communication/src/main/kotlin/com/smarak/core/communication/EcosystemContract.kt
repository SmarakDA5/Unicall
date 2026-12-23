package com.smarak.core.communication

import android.content.Context
import android.content.Intent

object EcosystemContract {
    const val PKG_UNILAND = "com.smarak.uniland"
    const val ACTION_LIVE_ACTIVITY = "com.smarak.ecosystem.ACTION_LIVE_ACTIVITY"
    const val EXTRA_SOURCE_APP = "extra_source_app"
    const val EXTRA_ACTIVITY_TYPE = "extra_activity_type"
    const val EXTRA_ACTIVITY_ID = "extra_activity_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_SUBTITLE = "extra_subtitle"
    const val EXTRA_ACTIVE = "extra_active"
    const val EXTRA_START_TIME_MS = "extra_start_time_ms"
    const val EXTRA_PROGRESS = "extra_progress"
    const val TYPE_CALL = "call"

    fun sendCallActivityToUniland(
        context: Context,
        title: String,
        subtitle: String,
        active: Boolean,
        startTimeMs: Long = System.currentTimeMillis(),
    ) {
        val intent = Intent(ACTION_LIVE_ACTIVITY).apply {
            setPackage(PKG_UNILAND)
            putExtra(EXTRA_SOURCE_APP, context.packageName)
            putExtra(EXTRA_ACTIVITY_ID, "unicall_active_call")
            putExtra(EXTRA_ACTIVITY_TYPE, TYPE_CALL)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_SUBTITLE, subtitle)
            putExtra(EXTRA_ACTIVE, active)
            putExtra(EXTRA_START_TIME_MS, startTimeMs)
            putExtra(EXTRA_PROGRESS, -1f)
        }
        context.sendBroadcast(intent)
    }
}
