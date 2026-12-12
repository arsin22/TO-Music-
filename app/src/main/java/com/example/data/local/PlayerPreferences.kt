package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.EqPreset
import com.example.data.model.NotificationStyle
import com.example.data.model.RepeatMode
import com.example.data.model.VocalIsolationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "avaplayer_prefs")

data class EqSettingsState(
    val preset: EqPreset = EqPreset.FLAT,
    val gainsDb: List<Int> = listOf(0, 0, 0, 0, 0),
    val playbackRate: Float = 1f,
    val volume: Float = 0.85f,
    val fastScrubSpeed: Float = 2.0f,
    val vocalIsolationMode: VocalIsolationMode = VocalIsolationMode.NORMAL
)

data class AppearanceSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val touchFeedbackEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val neutralBackground: Boolean = false,
    val notificationStyle: NotificationStyle = NotificationStyle.SYSTEM_NATIVE
)

data class PlaybackResumeState(
    val lastTrackId: String? = null,
    val lastPositionMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val manualQueueIds: List<String> = emptyList()
)

class PlayerPreferences(private val context: Context) {
    private object Keys {
        val SEEDED = booleanPreferencesKey("avaplayer_seeded_v1")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_GAINS = stringPreferencesKey("eq_gains")
        val PLAYBACK_RATE = floatPreferencesKey("playback_rate")
        val VOLUME = floatPreferencesKey("volume")
        val FAST_SCRUB_SPEED = floatPreferencesKey("fast_scrub_speed")
        val VOCAL_ISOLATION_MODE = stringPreferencesKey("vocal_isolation_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val TOUCH_FEEDBACK = booleanPreferencesKey("touch_feedback_enabled")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion_enabled")
        val NEUTRAL_BACKGROUND = booleanPreferencesKey("neutral_background_enabled")
        val NOTIFICATION_STYLE = stringPreferencesKey("notification_style")
        val IGNORED_MEDIASTORE_IDS = stringSetPreferencesKey("ignored_mediastore_ids")
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val MANUAL_QUEUE_IDS = stringPreferencesKey("manual_queue_ids")
    }

    val eqSettingsFlow: Flow<EqSettingsState> = context.dataStore.data.map { prefs ->
        val presetName = prefs[Keys.EQ_PRESET]
        val preset = EqPreset.entries.firstOrNull { it.name == presetName } ?: EqPreset.FLAT
        val gainsRaw = prefs[Keys.EQ_GAINS]
        val gains = gainsRaw
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: preset.gainsDb
        val rate = prefs[Keys.PLAYBACK_RATE] ?: 1f
        val vol = prefs[Keys.VOLUME] ?: 0.85f
        val rawScrubSpeed = prefs[Keys.FAST_SCRUB_SPEED] ?: 2.0f
        val scrubSpeed = if (kotlin.math.abs(rawScrubSpeed - 1.5f) < 0.1f) 1.5f else 2.0f
        val vocalName = prefs[Keys.VOCAL_ISOLATION_MODE]
        val vocalMode = VocalIsolationMode.entries.firstOrNull { it.name == vocalName }
            ?: VocalIsolationMode.NORMAL
        EqSettingsState(
            preset = preset,
            gainsDb = gains,
            playbackRate = rate.coerceIn(0.75f, 1.5f),
            volume = vol.coerceIn(0f, 1f),
            fastScrubSpeed = scrubSpeed,
            vocalIsolationMode = vocalMode
        )
    }

    val appearanceSettingsFlow: Flow<AppearanceSettingsState> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE]
        val theme = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.DARK
        val langName = prefs[Keys.APP_LANGUAGE]
        val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.SYSTEM
        val touchFeedback = prefs[Keys.TOUCH_FEEDBACK] ?: true
        val reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false
        val neutralBg = prefs[Keys.NEUTRAL_BACKGROUND] ?: false
        val styleName = prefs[Keys.NOTIFICATION_STYLE]
        val notifStyle = NotificationStyle.entries.firstOrNull { it.name == styleName }
            ?: NotificationStyle.SYSTEM_NATIVE
        AppearanceSettingsState(
            themeMode = theme,
            language = lang,
            touchFeedbackEnabled = touchFeedback,
            reduceMotion = reduceMotion,
            neutralBackground = neutralBg,
            notificationStyle = notifStyle
        )
    }

    val playbackResumeFlow: Flow<PlaybackResumeState> = context.dataStore.data.map { prefs ->
        val trackId = prefs[Keys.LAST_TRACK_ID]?.takeIf { it.isNotBlank() }
        val posMs = (prefs[Keys.LAST_POSITION_MS] ?: 0L).coerceAtLeast(0L)
        val shuffle = prefs[Keys.SHUFFLE_ENABLED] ?: false
        val repeatName = prefs[Keys.REPEAT_MODE]
        val repeatMode = RepeatMode.entries.firstOrNull { it.name == repeatName } ?: RepeatMode.ALL
        val queueJson = prefs[Keys.MANUAL_QUEUE_IDS]
        val queueIds = if (!queueJson.isNullOrBlank()) {
            runCatching { Json.decodeFromString<List<String>>(queueJson) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        PlaybackResumeState(
            lastTrackId = trackId,
            lastPositionMs = posMs,
            shuffle = shuffle,
            repeatMode = repeatMode,
            manualQueueIds = queueIds
        )
    }

    suspend fun isSeeded(): Boolean {
        return context.dataStore.data.map { it[Keys.SEEDED] ?: false }.first()
    }

    suspend fun setSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.SEEDED] = seeded }
    }

    suspend fun saveThemeMode(themeMode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun saveTouchFeedbackEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TOUCH_FEEDBACK] = enabled }
    }

    suspend fun saveReduceMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun saveNeutralBackground(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NEUTRAL_BACKGROUND] = enabled }
    }

    suspend fun saveNotificationStyle(style: NotificationStyle) {
        context.dataStore.edit { it[Keys.NOTIFICATION_STYLE] = style.name }
    }

    suspend fun getIgnoredMediaStoreIds(): Set<String> {
        return context.dataStore.data.map { it[Keys.IGNORED_MEDIASTORE_IDS] ?: emptySet() }.first()
    }

    suspend fun addIgnoredMediaStoreIds(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.IGNORED_MEDIASTORE_IDS] ?: emptySet()
            prefs[Keys.IGNORED_MEDIASTORE_IDS] = current + ids
        }
    }

    suspend fun clearIgnoredMediaStoreIds() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.IGNORED_MEDIASTORE_IDS)
        }
    }

    suspend fun saveEqSettings(preset: EqPreset, gainsDb: List<Int>, playbackRate: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EQ_PRESET] = preset.name
            prefs[Keys.EQ_GAINS] = gainsDb.joinToString(",")
            prefs[Keys.PLAYBACK_RATE] = playbackRate
        }
    }

    suspend fun saveVolume(volume: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun saveFastScrubSpeed(speed: Float) {
        val normalized = if (kotlin.math.abs(speed - 1.5f) < 0.1f) 1.5f else 2.0f
        context.dataStore.edit { prefs ->
            prefs[Keys.FAST_SCRUB_SPEED] = normalized
        }
    }

    suspend fun saveVocalIsolationMode(mode: VocalIsolationMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VOCAL_ISOLATION_MODE] = mode.name
        }
    }

    suspend fun savePlaybackCheckpoint(trackId: String?, positionMs: Long) {
        context.dataStore.edit { prefs ->
            if (trackId.isNullOrBlank()) {
                prefs.remove(Keys.LAST_TRACK_ID)
                prefs[Keys.LAST_POSITION_MS] = 0L
            } else {
                prefs[Keys.LAST_TRACK_ID] = trackId
                prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            }
        }
    }

    suspend fun saveShuffle(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHUFFLE_ENABLED] = enabled
        }
    }

    suspend fun saveRepeatMode(mode: RepeatMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REPEAT_MODE] = mode.name
        }
    }

    suspend fun saveManualQueue(ids: List<String>) {
        context.dataStore.edit { prefs ->
            if (ids.isEmpty()) {
                prefs.remove(Keys.MANUAL_QUEUE_IDS)
            } else {
                prefs[Keys.MANUAL_QUEUE_IDS] = Json.encodeToString(ids)
            }
        }
    }
}
