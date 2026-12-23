package com.smarak.unicall.feature.calllog

import android.content.Context
import android.provider.CallLog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smarak.core.common.CallDirection
import com.smarak.core.common.CallLogRecord
import com.smarak.core.design.UniCard
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniEmptyState
import com.smarak.core.rust.UnicallNative
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CallLogRepository {
    suspend fun loadRecent(context: Context, limit: Int = 100): List<CallLogRecord> = withContext(Dispatchers.IO) {
        val list = mutableListOf<CallLogRecord>()
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls._ID,
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.TYPE,
                    CallLog.Calls.DATE,
                    CallLog.Calls.DURATION,
                ),
                null,
                null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { c ->
                val idIdx = c.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numIdx = c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = c.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = c.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durIdx = c.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                while (c.moveToNext() && list.size < limit) {
                    val dir = when (c.getInt(typeIdx)) {
                        CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                        CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                        else -> CallDirection.UNKNOWN
                    }
                    list.add(
                        CallLogRecord(
                            id = c.getLong(idIdx),
                            number = c.getString(numIdx).orEmpty(),
                            cachedName = c.getString(nameIdx),
                            direction = dir,
                            timestampMs = c.getLong(dateIdx),
                            durationSeconds = c.getLong(durIdx),
                        ),
                    )
                }
            }
        }
        list
    }
}

@Composable
fun CallHistoryScreen(
    records: List<CallLogRecord>,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onCall: (String) -> Unit,
) {
    val formatter = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text("Recents", style = MaterialTheme.typography.headlineMedium, color = UniDesign.colors.textPrimary)
        Spacer(Modifier.height(12.dp))

        if (!hasPermission) {
            UniEmptyState(
                icon = Icons.Rounded.History,
                title = "Call log access required",
                subtitle = "Grant Call Log permission to view incoming, outgoing, and missed calls.",
            )
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = UniDesign.colors.accent),
                ) { Text("Grant Call Log Access") }
            }
            return
        }

        if (records.isEmpty()) {
            UniEmptyState(
                icon = Icons.Rounded.History,
                title = "No recent calls",
                subtitle = "Your incoming, outgoing, and missed calls will appear here.",
            )
            return
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(records, key = { it.id }) { rec ->
                val icon = when (rec.direction) {
                    CallDirection.OUTGOING -> Icons.Rounded.CallMade
                    CallDirection.INCOMING -> Icons.Rounded.CallReceived
                    else -> Icons.Rounded.CallMissed
                }
                val tint = when (rec.direction) {
                    CallDirection.MISSED, CallDirection.REJECTED -> UniDesign.colors.danger
                    CallDirection.INCOMING -> UniDesign.colors.success
                    else -> UniDesign.colors.accent
                }
                UniCard(onClick = { onCall(rec.number) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                rec.cachedName?.takeIf { it.isNotBlank() } ?: UnicallNative.formatPhone(rec.number),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (rec.direction == CallDirection.MISSED) UniDesign.colors.danger else UniDesign.colors.textPrimary,
                            )
                            Text(
                                "${formatter.format(Date(rec.timestampMs))} · ${UnicallNative.formatDuration(rec.durationSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = UniDesign.colors.textSecondary,
                            )
                        }
                        IconButton(onClick = { onCall(rec.number) }) {
                            Icon(Icons.Rounded.Call, "Call back", tint = UniDesign.colors.success)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
    }
}
