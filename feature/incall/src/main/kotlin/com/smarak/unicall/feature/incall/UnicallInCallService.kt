package com.smarak.unicall.feature.incall

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.smarak.core.communication.EcosystemContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveCallUiState(
    val number: String = "",
    val callerName: String = "Unknown Caller",
    val state: Int = Call.STATE_DISCONNECTED,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false,
    val isOnHold: Boolean = false,
    val connectTimeMs: Long = 0L,
    val canHold: Boolean = false,
)

object CallStateHub {
    @Volatile
    var currentCall: Call? = null
    @Volatile
    var serviceRef: UnicallInCallService? = null

    private val _callState = MutableStateFlow<ActiveCallUiState?>(null)
    val callState: StateFlow<ActiveCallUiState?> = _callState.asStateFlow()

    fun update(state: ActiveCallUiState?) {
        _callState.value = state
    }

    fun answer() {
        currentCall?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY)
    }

    fun rejectOrEnd() {
        val c = currentCall ?: return
        val s = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) c.details.state else @Suppress("DEPRECATION") c.state
        if (s == Call.STATE_RINGING) {
            c.reject(false, null)
        } else {
            c.disconnect()
        }
    }

    fun toggleMute() {
        val cur = _callState.value ?: return
        serviceRef?.setMuted(!cur.isMuted)
        _callState.value = cur.copy(isMuted = !cur.isMuted)
    }

    fun toggleSpeaker() {
        val cur = _callState.value ?: return
        val nextRoute = if (cur.isSpeaker) CallAudioState.ROUTE_EARPIECE else CallAudioState.ROUTE_SPEAKER
        @Suppress("DEPRECATION")
        serviceRef?.setAudioRoute(nextRoute)
        _callState.value = cur.copy(isSpeaker = !cur.isSpeaker)
    }

    fun toggleHold() {
        val c = currentCall ?: return
        val cur = _callState.value ?: return
        if (cur.isOnHold) c.unhold() else c.hold()
    }

    fun sendDtmf(digit: Char) {
        currentCall?.playDtmfTone(digit)
        currentCall?.stopDtmfTone()
    }
}

/**
 * Sanctioned Android Telecom [InCallService]. Active only when the user explicitly grants
 * `ROLE_DIALER` to Unicall.
 */
class UnicallInCallService : InCallService() {
    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            publish(call, state)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            val s = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) details.state else @Suppress("DEPRECATION") call.state
            publish(call, s)
        }
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallStateHub.serviceRef = this
        CallStateHub.currentCall = call
        call.registerCallback(callback)
        val s = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) call.details.state else @Suppress("DEPRECATION") call.state
        publish(call, s)
        val uiIntent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(uiIntent) }
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        if (CallStateHub.currentCall == call) {
            CallStateHub.currentCall = null
            CallStateHub.update(null)
            EcosystemContract.sendCallActivityToUniland(
                context = applicationContext,
                title = "",
                subtitle = "",
                active = false,
            )
        }
        super.onCallRemoved(call)
    }

    private fun publish(call: Call, state: Int) {
        val handle = call.details.handle?.schemeSpecificPart.orEmpty()
        val displayName = call.details.callerDisplayName?.takeIf { it.isNotBlank() } ?: handle.ifBlank { "Unknown Caller" }
        val canHold = (call.details.callCapabilities and Call.Details.CAPABILITY_HOLD) != 0
        val connectTime = call.details.connectTimeMillis.takeIf { it > 0 } ?: System.currentTimeMillis()
        val audio = @Suppress("DEPRECATION") callAudioState
        val uiState = ActiveCallUiState(
            number = handle,
            callerName = displayName,
            state = state,
            isMuted = audio?.isMuted == true,
            isSpeaker = audio?.route == CallAudioState.ROUTE_SPEAKER,
            isOnHold = state == Call.STATE_HOLDING,
            connectTimeMs = connectTime,
            canHold = canHold,
        )
        CallStateHub.update(uiState)

        val statusLabel = when (state) {
            Call.STATE_RINGING -> "Incoming call"
            Call.STATE_DIALING, Call.STATE_CONNECTING -> "Dialing…"
            Call.STATE_ACTIVE -> "In call"
            Call.STATE_HOLDING -> "On hold"
            else -> ""
        }
        EcosystemContract.sendCallActivityToUniland(
            context = applicationContext,
            title = displayName,
            subtitle = statusLabel,
            active = state != Call.STATE_DISCONNECTED,
            startTimeMs = connectTime,
        )
    }
}
