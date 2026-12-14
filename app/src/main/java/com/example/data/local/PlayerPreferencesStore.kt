package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AspectRatioMode
import com.example.data.model.DecoderMode
import com.example.data.model.PlayerPrefs
import com.example.data.model.SubtitleEdgeStyle
import com.example.data.model.SubtitleStylePrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cloudcine_player_prefs"
)

class PlayerPreferencesStore(private val context: Context) {

    private object Keys {
        val DECODER_MODE = stringPreferencesKey("decoder_mode")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val DOUBLE_TAP_SECONDS = intPreferencesKey("double_tap_seconds")
        val AUTO_LANDSCAPE = booleanPreferencesKey("auto_landscape")
        val AD_SHIELD = booleanPreferencesKey("ad_shield")
        val SHOW_TELEMETRY = booleanPreferencesKey("show_telemetry")
        val SUB_FONT_SIZE = floatPreferencesKey("sub_font_size")
        val SUB_TEXT_COLOR = longPreferencesKey("sub_text_color")
        val SUB_BG_ALPHA = floatPreferencesKey("sub_bg_alpha")
        val SUB_EDGE_STYLE = stringPreferencesKey("sub_edge_style")
        val SUB_BOTTOM_PADDING = floatPreferencesKey("sub_bottom_padding")
        val SUB_SYNC_OFFSET = longPreferencesKey("sub_sync_offset")
        val SUB_BOLD = booleanPreferencesKey("sub_bold")
    }

    val playerPrefsFlow: Flow<PlayerPrefs> = context.playerPrefsDataStore.data.map { prefs ->
        val decoder = prefs[Keys.DECODER_MODE]?.let {
            runCatching { DecoderMode.valueOf(it) }.getOrNull()
        } ?: DecoderMode.AUTO_HW_PREFERRED

        val aspect = prefs[Keys.ASPECT_RATIO]?.let {
            runCatching { AspectRatioMode.valueOf(it) }.getOrNull()
        } ?: AspectRatioMode.FIT

        val edge = prefs[Keys.SUB_EDGE_STYLE]?.let {
            runCatching { SubtitleEdgeStyle.valueOf(it) }.getOrNull()
        } ?: SubtitleEdgeStyle.OUTLINE

        PlayerPrefs(
            decoderMode = decoder,
            defaultAspectRatio = aspect,
            doubleTapSeekSeconds = prefs[Keys.DOUBLE_TAP_SECONDS] ?: 10,
            autoLandscapeFullscreen = prefs[Keys.AUTO_LANDSCAPE] ?: true,
            adShieldEnabled = prefs[Keys.AD_SHIELD] ?: true,
            showTelemetryHud = prefs[Keys.SHOW_TELEMETRY] ?: false,
            subtitleStyle = SubtitleStylePrefs(
                fontSizeSp = prefs[Keys.SUB_FONT_SIZE] ?: 20f,
                textColorHex = prefs[Keys.SUB_TEXT_COLOR] ?: 0xFFFFFFFFL,
                backgroundAlpha = prefs[Keys.SUB_BG_ALPHA] ?: 0.55f,
                edgeStyle = edge,
                bottomPaddingDp = prefs[Keys.SUB_BOTTOM_PADDING] ?: 38f,
                syncOffsetMs = prefs[Keys.SUB_SYNC_OFFSET] ?: 0L,
                boldText = prefs[Keys.SUB_BOLD] ?: false
            )
        )
    }

    suspend fun updateDecoderMode(mode: DecoderMode) {
        context.playerPrefsDataStore.edit { it[Keys.DECODER_MODE] = mode.name }
    }

    suspend fun updateAspectRatio(mode: AspectRatioMode) {
        context.playerPrefsDataStore.edit { it[Keys.ASPECT_RATIO] = mode.name }
    }

    suspend fun updateDoubleTapSeconds(seconds: Int) {
        context.playerPrefsDataStore.edit { it[Keys.DOUBLE_TAP_SECONDS] = seconds }
    }

    suspend fun updateAutoLandscape(enabled: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.AUTO_LANDSCAPE] = enabled }
    }

    suspend fun updateAdShield(enabled: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.AD_SHIELD] = enabled }
    }

    suspend fun updateShowTelemetry(enabled: Boolean) {
        context.playerPrefsDataStore.edit { it[Keys.SHOW_TELEMETRY] = enabled }
    }

    suspend fun updateSubtitleStyle(style: SubtitleStylePrefs) {
        context.playerPrefsDataStore.edit { prefs ->
            prefs[Keys.SUB_FONT_SIZE] = style.fontSizeSp.coerceIn(12f, 38f)
            prefs[Keys.SUB_TEXT_COLOR] = style.textColorHex
            prefs[Keys.SUB_BG_ALPHA] = style.backgroundAlpha.coerceIn(0f, 1f)
            prefs[Keys.SUB_EDGE_STYLE] = style.edgeStyle.name
            prefs[Keys.SUB_BOTTOM_PADDING] = style.bottomPaddingDp.coerceIn(8f, 120f)
            prefs[Keys.SUB_SYNC_OFFSET] = style.syncOffsetMs.coerceIn(-10_000L, 10_000L)
            prefs[Keys.SUB_BOLD] = style.boldText
        }
    }
}
