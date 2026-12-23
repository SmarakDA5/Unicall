package com.smarak.unicall.feature.incall

import android.os.Bundle
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniTheme
import com.smarak.core.rust.UnicallNative
import kotlinx.coroutines.delay

class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        setContent {
            UniTheme(darkTheme = true) {
                val state by CallStateHub.callState.collectAsState()
                LaunchedEffect(state) {
                    if (state == null || state?.state == Call.STATE_DISCONNECTED) {
                        finish()
                    }
                }
                state?.let { callUi -> InCallScreen(callUi) }
            }
        }
    }
}

@Composable
private fun InCallScreen(ui: ActiveCallUiState) {
    var elapsedSec by remember(ui.connectTimeMs) { mutableLongStateOf(0L) }
    var showKeypad by remember { mutableStateOf(false) }

    LaunchedEffect(ui.state, ui.connectTimeMs) {
        while (ui.state == Call.STATE_ACTIVE) {
            elapsedSec = ((System.currentTimeMillis() - ui.connectTimeMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val statusText = when (ui.state) {
        Call.STATE_RINGING -> "Incoming call"
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "Calling…"
        Call.STATE_HOLDING -> "On hold"
        Call.STATE_ACTIVE -> UnicallNative.formatDuration(elapsedSec)
        else -> "Ended"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0A1120), Color(0xFF050608))),
            )
            .padding(horizontal = 24.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(UniDesign.colors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Person, null, tint = UniDesign.colors.accent, modifier = Modifier.size(52.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(ui.callerName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(UnicallNative.formatPhone(ui.number), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF98A2B3))
            Spacer(Modifier.height(8.dp))
            Text(statusText, color = UniDesign.colors.accent, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }

        if (showKeypad) {
            val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf('*', '0', '#'))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { ch ->
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.size(62.dp),
                                onClick = { CallStateHub.sendDtmf(ch) },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(ch.toString(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            if (ui.state != Call.STATE_RINGING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallControlCircle(
                        icon = if (ui.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        label = "Mute",
                        active = ui.isMuted,
                        onClick = { CallStateHub.toggleMute() },
                    )
                    CallControlCircle(
                        icon = Icons.Rounded.Dialpad,
                        label = "Keypad",
                        active = showKeypad,
                        onClick = { showKeypad = !showKeypad },
                    )
                    CallControlCircle(
                        icon = Icons.Rounded.VolumeUp,
                        label = "Speaker",
                        active = ui.isSpeaker,
                        onClick = { CallStateHub.toggleSpeaker() },
                    )
                    if (ui.canHold) {
                        CallControlCircle(
                            icon = Icons.Rounded.Pause,
                            label = "Hold",
                            active = ui.isOnHold,
                            onClick = { CallStateHub.toggleHold() },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFEF4444),
                    modifier = Modifier.size(72.dp),
                    onClick = { CallStateHub.rejectOrEnd() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CallEnd, "End or Decline", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
                if (ui.state == Call.STATE_RINGING) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF10B981),
                        modifier = Modifier.size(72.dp),
                        onClick = { CallStateHub.answer() },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Call, "Answer", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = if (active) UniDesign.colors.accent else Color.White.copy(alpha = 0.12f),
            modifier = Modifier.size(58.dp),
            onClick = onClick,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, label, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color(0xFFB5BDCB), fontSize = 11.sp)
    }
}
