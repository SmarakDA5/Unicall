package com.smarak.unicall.feature.dialer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.TelecomManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarak.core.common.ContactRecord
import com.smarak.core.design.UniCard
import com.smarak.core.design.UniDesign
import com.smarak.core.rust.UnicallNative

fun placeCall(context: Context, rawNumber: String) {
    val clean = UnicallNative.normalize(rawNumber)
    if (clean.isBlank()) return
    val uri = Uri.fromParts("tel", clean, null)
    val tm = context.getSystemService(TelecomManager::class.java)
    runCatching {
        tm?.placeCall(uri, null)
    }.onFailure {
        val dialIntent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(dialIntent) }
    }
}

private data class KeypadKey(val digit: String, val letters: String)

private val keypadRows = listOf(
    listOf(KeypadKey("1", ""), KeypadKey("2", "ABC"), KeypadKey("3", "DEF")),
    listOf(KeypadKey("4", "GHI"), KeypadKey("5", "JKL"), KeypadKey("6", "MNO")),
    listOf(KeypadKey("7", "PQRS"), KeypadKey("8", "TUV"), KeypadKey("9", "WXYZ")),
    listOf(KeypadKey("*", ""), KeypadKey("0", "+"), KeypadKey("#", "")),
)

@Composable
fun DialerScreen(
    contacts: List<ContactRecord>,
    onCall: (String) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var input by remember { mutableStateOf("") }

    val matchedContacts = remember(contacts, input) {
        if (input.isBlank()) contacts.filter { it.starred }.take(5)
        else contacts
            .mapNotNull { c ->
                val best = c.phoneNumbers.maxOfOrNull { num -> UnicallNative.matchScore(c.displayName, num, input) }
                    ?: UnicallNative.matchScore(c.displayName, "", input)
                if (best > 0) c to best else null
            }
            .sortedByDescending { it.second }
            .take(5)
            .map { it.first }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 84.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Smart T9 Match Results (Rust-powered!)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (matchedContacts.isNotEmpty()) {
                items(matchedContacts, key = { it.id }) { c ->
                    UniCard(onClick = { c.phoneNumbers.firstOrNull()?.let(onCall) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(UniDesign.colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    c.displayName.take(1).uppercase(),
                                    color = UniDesign.colors.accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.displayName, style = MaterialTheme.typography.titleMedium, color = UniDesign.colors.textPrimary)
                                    if (c.starred) {
                                        Spacer(Modifier.size(6.dp))
                                        Icon(Icons.Rounded.Star, null, tint = UniDesign.colors.warning, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Text(
                                    UnicallNative.formatPhone(c.phoneNumbers.firstOrNull().orEmpty()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UniDesign.colors.textSecondary,
                                )
                            }
                            Icon(Icons.Rounded.Call, null, tint = UniDesign.colors.success)
                        }
                    }
                }
            }
        }

        // Number Display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (input.isEmpty()) "Enter number or T9 name" else UnicallNative.formatPhone(input),
                fontSize = if (input.isEmpty()) 16.sp else 28.sp,
                fontWeight = if (input.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                color = if (input.isEmpty()) UniDesign.colors.textSecondary else UniDesign.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            if (input.isNotEmpty()) {
                IconButton(onClick = { input = input.dropLast(1) }) {
                    Icon(Icons.Rounded.Backspace, "Backspace", tint = UniDesign.colors.textSecondary)
                }
            }
        }

        // Numeric Keypad
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            keypadRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    row.forEach { key ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = UniDesign.colors.card,
                            modifier = Modifier
                                .size(width = 88.dp, height = 60.dp)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    input += key.digit
                                },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(key.digit, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = UniDesign.colors.textPrimary)
                                if (key.letters.isNotEmpty()) {
                                    Text(key.letters, fontSize = 9.sp, letterSpacing = 1.sp, color = UniDesign.colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = UniDesign.colors.success,
                    modifier = Modifier.size(68.dp),
                    onClick = { if (input.isNotBlank()) onCall(input) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Call, "Call", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}
