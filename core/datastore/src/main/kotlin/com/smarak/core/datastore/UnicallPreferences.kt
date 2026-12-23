package com.smarak.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarak.core.common.EcoAccentColor
import com.smarak.core.common.SharedEcosystemSettings
import com.smarak.core.common.UnicallSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.unicallStore by preferencesDataStore("unicall_prefs")

class UnicallPreferences(private val context: Context) {
    private object Keys {
        val ISLAND_SYNC = booleanPreferencesKey("island_sync")
        val DIAL_HAPTICS = booleanPreferencesKey("dial_haptics")
        val DARK = booleanPreferencesKey("dark_theme")
        val ACCENT = stringPreferencesKey("accent")
    }

    val settingsFlow: Flow<UnicallSettings> = context.unicallStore.data.map { p ->
        UnicallSettings(
            islandCallIntegration = p[Keys.ISLAND_SYNC] ?: true,
            dialPadHaptics = p[Keys.DIAL_HAPTICS] ?: true,
            shared = SharedEcosystemSettings(
                darkTheme = p[Keys.DARK] ?: true,
                accentId = p[Keys.ACCENT] ?: EcoAccentColor.ORIGIN_BLUE.id,
            ),
        )
    }

    suspend fun setIslandSync(enabled: Boolean) {
        context.unicallStore.edit { it[Keys.ISLAND_SYNC] = enabled }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.unicallStore.edit { it[Keys.DARK] = enabled }
    }

    suspend fun setAccent(accentId: String) {
        context.unicallStore.edit { it[Keys.ACCENT] = accentId }
    }
}
