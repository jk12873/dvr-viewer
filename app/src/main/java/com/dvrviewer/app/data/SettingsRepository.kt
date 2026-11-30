package com.dvrviewer.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.DvrSettings
import com.dvrviewer.app.domain.model.StreamQuality
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dvr_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val credentialStore: CredentialStore
) {
    private val credentialsFlow = MutableStateFlow(credentialStore.getCredentials())

    val settings: Flow<DvrSettings> = combine(
        context.dataStore.data,
        credentialsFlow
    ) { prefs, creds ->
        val channelCount = (prefs[KEY_CHANNEL_COUNT] ?: 8).coerceIn(4, 16)
        val channels = (1..channelCount).map { ch ->
            ChannelConfig(
                channelNumber = ch,
                name = prefs[channelNameKey(ch)]?.takeIf { it.isNotBlank() } ?: "Camera $ch",
                customRtspUrl = prefs[channelCustomUrlKey(ch)] ?: "",
                isFavorite = prefs[channelFavoriteKey(ch)] ?: false
            )
        }

        DvrSettings(
            isConfigured = prefs[KEY_CONFIGURED] ?: false,
            ip = prefs[KEY_IP] ?: "",
            port = prefs[KEY_PORT] ?: 554,
            username = creds.username,
            password = creds.password,
            channelCount = channelCount,
            gridPageSize = prefs[KEY_GRID_PAGE_SIZE] ?: 4,
            gridQuality = StreamQuality.entries.getOrElse(prefs[KEY_GRID_QUALITY] ?: StreamQuality.SUB.ordinal) {
                StreamQuality.SUB
            },
            fullscreenQuality = StreamQuality.entries.getOrElse(prefs[KEY_FULLSCREEN_QUALITY] ?: StreamQuality.MAIN.ordinal) {
                StreamQuality.MAIN
            },
            forceRtpTcp = prefs[KEY_FORCE_TCP] ?: true,
            muteGridAudio = prefs[KEY_MUTE_GRID] ?: true,
            autoCycleSeconds = prefs[KEY_AUTO_CYCLE_SECONDS] ?: 15,
            channels = channels
        )
    }

    suspend fun saveConnection(
        ip: String,
        port: Int,
        username: String,
        password: String,
        channelCount: Int
    ) {
        credentialStore.saveCredentials(username, password)
        credentialsFlow.value = DvrCredentials(username = username, password = password)

        context.dataStore.edit { prefs ->
            prefs[KEY_CONFIGURED] = true
            prefs[KEY_IP] = ip.trim()
            prefs[KEY_PORT] = port
            prefs[KEY_CHANNEL_COUNT] = channelCount
        }
    }

    suspend fun updatePreferences(
        gridPageSize: Int,
        gridQuality: StreamQuality,
        fullscreenQuality: StreamQuality,
        forceRtpTcp: Boolean,
        muteGridAudio: Boolean,
        autoCycleSeconds: Int
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GRID_PAGE_SIZE] = gridPageSize
            prefs[KEY_GRID_QUALITY] = gridQuality.ordinal
            prefs[KEY_FULLSCREEN_QUALITY] = fullscreenQuality.ordinal
            prefs[KEY_FORCE_TCP] = forceRtpTcp
            prefs[KEY_MUTE_GRID] = muteGridAudio
            prefs[KEY_AUTO_CYCLE_SECONDS] = autoCycleSeconds
        }
    }

    suspend fun updateChannel(
        channelNumber: Int,
        name: String,
        customRtspUrl: String,
        isFavorite: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[channelNameKey(channelNumber)] = name.trim().ifEmpty { "Camera $channelNumber" }
            prefs[channelCustomUrlKey(channelNumber)] = customRtspUrl.trim()
            prefs[channelFavoriteKey(channelNumber)] = isFavorite
        }
    }

    suspend fun toggleFavorite(channelNumber: Int) {
        context.dataStore.edit { prefs ->
            val key = channelFavoriteKey(channelNumber)
            val current = prefs[key] ?: false
            prefs[key] = !current
        }
    }

    suspend fun clearCredentials() {
        credentialStore.clearCredentials()
        credentialsFlow.value = DvrCredentials(username = "", password = "")
        context.dataStore.edit { prefs ->
            prefs[KEY_CONFIGURED] = false
            prefs[KEY_IP] = ""
            prefs[KEY_PORT] = 554
        }
    }

    companion object {
        private val KEY_CONFIGURED = booleanPreferencesKey("configured")
        private val KEY_IP = stringPreferencesKey("dvr_ip")
        private val KEY_PORT = intPreferencesKey("dvr_port")
        private val KEY_CHANNEL_COUNT = intPreferencesKey("channel_count")
        private val KEY_GRID_PAGE_SIZE = intPreferencesKey("grid_page_size")
        private val KEY_GRID_QUALITY = intPreferencesKey("grid_quality")
        private val KEY_FULLSCREEN_QUALITY = intPreferencesKey("fullscreen_quality")
        private val KEY_FORCE_TCP = booleanPreferencesKey("force_rtp_tcp")
        private val KEY_MUTE_GRID = booleanPreferencesKey("mute_grid_audio")
        private val KEY_AUTO_CYCLE_SECONDS = intPreferencesKey("auto_cycle_seconds")

        private fun channelNameKey(ch: Int) = stringPreferencesKey("ch_${ch}_name")
        private fun channelCustomUrlKey(ch: Int) = stringPreferencesKey("ch_${ch}_custom_url")
        private fun channelFavoriteKey(ch: Int) = booleanPreferencesKey("ch_${ch}_fav")
    }
}
