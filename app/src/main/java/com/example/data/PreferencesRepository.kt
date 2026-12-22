package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.senszDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sensz_salin_id"
)

data class AppPreferences(
    val currentPos: Int = 0,
    val overlayScale: Float = 1.0f,
    val overlayX: Int = 40,
    val overlayY: Int = 220,
    val panelOpacity: Float = 0.93f,
    val neonCycleEnabled: Boolean = true,
    val neonColorIndex: Int = 0,
    val neonSpeedMs: Long = 500L,
    val autoAdvanceOnCopy: Boolean = true,
    val copyIdOnly: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val totalCopiedCount: Int = 0,
    val customLogoVersion: Long = 0L
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val CURRENT_POS = intPreferencesKey("pos")
        val OVERLAY_SCALE = floatPreferencesKey("skala")
        val OVERLAY_X = intPreferencesKey("overlay_x")
        val OVERLAY_Y = intPreferencesKey("overlay_y")
        val PANEL_OPACITY = floatPreferencesKey("panel_opacity")
        val NEON_CYCLE_ENABLED = booleanPreferencesKey("neon_cycle_enabled")
        val NEON_COLOR_INDEX = intPreferencesKey("neon_color_index")
        val NEON_SPEED_MS = longPreferencesKey("neon_speed_ms")
        val AUTO_ADVANCE = booleanPreferencesKey("auto_advance")
        val COPY_ID_ONLY = booleanPreferencesKey("copy_id_only")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val TOTAL_COPIED = intPreferencesKey("total_copied")
        val CUSTOM_LOGO_VERSION = longPreferencesKey("custom_logo_version")
    }

    val preferencesFlow: Flow<AppPreferences> = context.senszDataStore.data.map { prefs ->
        AppPreferences(
            currentPos = (prefs[Keys.CURRENT_POS] ?: 0).coerceAtLeast(0),
            overlayScale = (prefs[Keys.OVERLAY_SCALE] ?: 1.0f).coerceIn(0.7f, 1.6f),
            overlayX = prefs[Keys.OVERLAY_X] ?: 40,
            overlayY = prefs[Keys.OVERLAY_Y] ?: 220,
            panelOpacity = (prefs[Keys.PANEL_OPACITY] ?: 0.93f).coerceIn(0.60f, 1.0f),
            neonCycleEnabled = prefs[Keys.NEON_CYCLE_ENABLED] ?: true,
            neonColorIndex = (prefs[Keys.NEON_COLOR_INDEX] ?: 0).coerceIn(0, 5),
            neonSpeedMs = (prefs[Keys.NEON_SPEED_MS] ?: 500L).coerceIn(300L, 2000L),
            autoAdvanceOnCopy = prefs[Keys.AUTO_ADVANCE] ?: true,
            copyIdOnly = prefs[Keys.COPY_ID_ONLY] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            totalCopiedCount = (prefs[Keys.TOTAL_COPIED] ?: 0).coerceAtLeast(0),
            customLogoVersion = prefs[Keys.CUSTOM_LOGO_VERSION] ?: 0L
        )
    }

    suspend fun setCurrentPos(pos: Int) {
        context.senszDataStore.edit { it[Keys.CURRENT_POS] = pos.coerceAtLeast(0) }
    }

    suspend fun setOverlayScale(scale: Float) {
        context.senszDataStore.edit { it[Keys.OVERLAY_SCALE] = scale.coerceIn(0.7f, 1.6f) }
    }

    suspend fun setOverlayPosition(x: Int, y: Int) {
        context.senszDataStore.edit {
            it[Keys.OVERLAY_X] = x
            it[Keys.OVERLAY_Y] = y
        }
    }

    suspend fun setPanelOpacity(opacity: Float) {
        context.senszDataStore.edit { it[Keys.PANEL_OPACITY] = opacity.coerceIn(0.60f, 1.0f) }
    }

    suspend fun setNeonCycleEnabled(enabled: Boolean) {
        context.senszDataStore.edit { it[Keys.NEON_CYCLE_ENABLED] = enabled }
    }

    suspend fun setNeonColorIndex(index: Int) {
        context.senszDataStore.edit { it[Keys.NEON_COLOR_INDEX] = index.coerceIn(0, 5) }
    }

    suspend fun setNeonSpeedMs(speedMs: Long) {
        context.senszDataStore.edit { it[Keys.NEON_SPEED_MS] = speedMs.coerceIn(300L, 2000L) }
    }

    suspend fun setAutoAdvanceOnCopy(enabled: Boolean) {
        context.senszDataStore.edit { it[Keys.AUTO_ADVANCE] = enabled }
    }

    suspend fun setCopyIdOnly(enabled: Boolean) {
        context.senszDataStore.edit { it[Keys.COPY_ID_ONLY] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.senszDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun incrementCopiedCount() {
        context.senszDataStore.edit {
            it[Keys.TOTAL_COPIED] = (it[Keys.TOTAL_COPIED] ?: 0) + 1
        }
    }

    suspend fun resetCopiedCount() {
        context.senszDataStore.edit { it[Keys.TOTAL_COPIED] = 0 }
    }

    suspend fun bumpCustomLogoVersion() {
        context.senszDataStore.edit { it[Keys.CUSTOM_LOGO_VERSION] = System.currentTimeMillis() }
    }
}
