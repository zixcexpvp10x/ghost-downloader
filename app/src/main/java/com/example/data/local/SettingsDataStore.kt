package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AudioFormat
import com.example.data.model.ThreeGpProfile
import com.example.data.model.UserSettings
import com.example.data.model.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ghostDataStore: DataStore<Preferences> by preferencesDataStore(name = "ghost_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DEFAULT_VIDEO_QUALITY = stringPreferencesKey("default_video_quality")
        val DEFAULT_AUDIO_FORMAT = stringPreferencesKey("default_audio_format")
        val DEFAULT_3GP_PROFILE = stringPreferencesKey("default_3gp_profile")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val AUTO_ANALYZE_CLIPBOARD = booleanPreferencesKey("auto_analyze_clipboard")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.ghostDataStore.data.map { prefs ->
        UserSettings(
            defaultVideoQuality = VideoQuality.fromLabel(prefs[Keys.DEFAULT_VIDEO_QUALITY] ?: VideoQuality.P720.shortLabel),
            defaultAudioFormat = AudioFormat.fromExt(prefs[Keys.DEFAULT_AUDIO_FORMAT] ?: AudioFormat.M4A.ext),
            defaultThreeGpProfile = ThreeGpProfile.fromName(prefs[Keys.DEFAULT_3GP_PROFILE] ?: ThreeGpProfile.QCIF_144P.name),
            maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 3).coerceIn(1, 5),
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
            autoAnalyzeClipboard = prefs[Keys.AUTO_ANALYZE_CLIPBOARD] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setDefaultVideoQuality(quality: VideoQuality) {
        context.ghostDataStore.edit { it[Keys.DEFAULT_VIDEO_QUALITY] = quality.shortLabel }
    }

    suspend fun setDefaultAudioFormat(format: AudioFormat) {
        context.ghostDataStore.edit { it[Keys.DEFAULT_AUDIO_FORMAT] = format.ext }
    }

    suspend fun setDefaultThreeGpProfile(profile: ThreeGpProfile) {
        context.ghostDataStore.edit { it[Keys.DEFAULT_3GP_PROFILE] = profile.name }
    }

    suspend fun setMaxConcurrentDownloads(count: Int) {
        context.ghostDataStore.edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 5) }
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.ghostDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun setAutoAnalyzeClipboard(enabled: Boolean) {
        context.ghostDataStore.edit { it[Keys.AUTO_ANALYZE_CLIPBOARD] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.ghostDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
