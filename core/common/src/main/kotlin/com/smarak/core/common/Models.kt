package com.smarak.core.common

enum class EcoAccentColor(val id: String, val label: String, val hex: Long) {
    ORIGIN_BLUE("blue", "Origin Blue", 0xFF3B82F6),
    SUNSET_CORAL("coral", "Sunset Coral", 0xFFFF6B57),
    EMERALD_PULSE("emerald", "Emerald Pulse", 0xFF10B981),
    IRIS_VIOLET("violet", "Iris Violet", 0xFF8B5CF6),
    AMBER_GOLD("amber", "Amber Gold", 0xFFF59E0B),
}

data class SharedEcosystemSettings(
    val darkTheme: Boolean = true,
    val followSystemTheme: Boolean = false,
    val accentId: String = EcoAccentColor.ORIGIN_BLUE.id,
    val animationSpeed: Float = 1.0f,
    val hapticFeedback: Boolean = true,
)

data class UnicallSettings(
    val islandCallIntegration: Boolean = true,
    val dialPadHaptics: Boolean = true,
    val shared: SharedEcosystemSettings = SharedEcosystemSettings(),
)

data class ContactRecord(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumbers: List<String>,
    val emails: List<String> = emptyList(),
    val photoUri: String? = null,
    val starred: Boolean = false,
)

enum class CallDirection { INCOMING, OUTGOING, MISSED, REJECTED, UNKNOWN }

data class CallLogRecord(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val direction: CallDirection,
    val timestampMs: Long,
    val durationSeconds: Long,
)
