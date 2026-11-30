package com.dvrviewer.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvrviewer.app.data.SettingsRepository
import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.StreamQuality
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val ip: String = "",
    val port: String = "554",
    val username: String = "admin",
    val password: String = "",
    val channelCount: Int = 8,
    val gridPageSize: Int = 4,
    val gridQuality: StreamQuality = StreamQuality.SUB,
    val fullscreenQuality: StreamQuality = StreamQuality.MAIN,
    val forceRtpTcp: Boolean = true,
    val muteGridAudio: Boolean = true,
    val autoCycleSeconds: Int = 15,
    val channels: List<ChannelConfig> = emptyList(),
    val editingChannel: ChannelConfig? = null,
    val savedNotice: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        ip = if (current.ip.isEmpty()) settings.ip else current.ip,
                        port = if (current.port == "554" && settings.port != 554) settings.port.toString() else current.port,
                        username = if (current.username == "admin" && settings.username != "admin") settings.username else current.username,
                        password = if (current.password.isEmpty()) settings.password else current.password,
                        channelCount = settings.channelCount,
                        gridPageSize = settings.gridPageSize,
                        gridQuality = settings.gridQuality,
                        fullscreenQuality = settings.fullscreenQuality,
                        forceRtpTcp = settings.forceRtpTcp,
                        muteGridAudio = settings.muteGridAudio,
                        autoCycleSeconds = settings.autoCycleSeconds,
                        channels = settings.channels
                    )
                }
            }
        }
        viewModelScope.launch {
            val s = settingsRepository.settings.first()
            _uiState.update {
                it.copy(
                    ip = s.ip,
                    port = s.port.toString(),
                    username = s.username,
                    password = s.password,
                    channelCount = s.channelCount,
                    gridPageSize = s.gridPageSize,
                    gridQuality = s.gridQuality,
                    fullscreenQuality = s.fullscreenQuality,
                    forceRtpTcp = s.forceRtpTcp,
                    muteGridAudio = s.muteGridAudio,
                    autoCycleSeconds = s.autoCycleSeconds,
                    channels = s.channels
                )
            }
        }
    }

    fun updateIp(v: String) = _uiState.update { it.copy(ip = v, savedNotice = null) }
    fun updatePort(v: String) = _uiState.update { it.copy(port = v.filter(Char::isDigit), savedNotice = null) }
    fun updateUsername(v: String) = _uiState.update { it.copy(username = v, savedNotice = null) }
    fun updatePassword(v: String) = _uiState.update { it.copy(password = v, savedNotice = null) }
    fun updateChannelCount(count: Int) = _uiState.update { it.copy(channelCount = count) }
    fun updateGridPageSize(size: Int) = _uiState.update { it.copy(gridPageSize = size) }
    fun updateGridQuality(q: StreamQuality) = _uiState.update { it.copy(gridQuality = q) }
    fun updateFullscreenQuality(q: StreamQuality) = _uiState.update { it.copy(fullscreenQuality = q) }
    fun toggleForceTcp() = _uiState.update { it.copy(forceRtpTcp = !it.forceRtpTcp) }
    fun toggleMuteGrid() = _uiState.update { it.copy(muteGridAudio = !it.muteGridAudio) }
    fun updateAutoCycleSeconds(sec: Int) = _uiState.update { it.copy(autoCycleSeconds = sec) }

    fun startEditingChannel(channel: ChannelConfig) {
        _uiState.update { it.copy(editingChannel = channel) }
    }

    fun cancelEditingChannel() {
        _uiState.update { it.copy(editingChannel = null) }
    }

    fun saveChannelEdit(channelNumber: Int, name: String, customUrl: String, isFavorite: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateChannel(
                channelNumber = channelNumber,
                name = name,
                customRtspUrl = customUrl,
                isFavorite = isFavorite
            )
            _uiState.update { it.copy(editingChannel = null, savedNotice = "Updated Channel $channelNumber") }
        }
    }

    fun toggleFavorite(channelNumber: Int) {
        viewModelScope.launch {
            settingsRepository.toggleFavorite(channelNumber)
        }
    }

    fun saveAll(onDone: () -> Unit) {
        val s = _uiState.value
        val port = s.port.toIntOrNull()?.takeIf { it in 1..65535 } ?: 554
        viewModelScope.launch {
            settingsRepository.saveConnection(
                ip = s.ip,
                port = port,
                username = s.username,
                password = s.password,
                channelCount = s.channelCount
            )
            settingsRepository.updatePreferences(
                gridPageSize = s.gridPageSize,
                gridQuality = s.gridQuality,
                fullscreenQuality = s.fullscreenQuality,
                forceRtpTcp = s.forceRtpTcp,
                muteGridAudio = s.muteGridAudio,
                autoCycleSeconds = s.autoCycleSeconds
            )
            _uiState.update { it.copy(savedNotice = "Settings saved") }
            onDone()
        }
    }

    fun clearCredentials(onClearedToSetup: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.clearCredentials()
            _uiState.update {
                it.copy(
                    ip = "",
                    port = "554",
                    username = "",
                    password = "",
                    savedNotice = "Credentials cleared"
                )
            }
            onClearedToSetup()
        }
    }
}
