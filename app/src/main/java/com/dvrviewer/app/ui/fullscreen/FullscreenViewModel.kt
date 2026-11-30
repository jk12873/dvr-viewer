package com.dvrviewer.app.ui.fullscreen

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvrviewer.app.data.SettingsRepository
import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.DvrSettings
import com.dvrviewer.app.domain.model.StreamState
import com.dvrviewer.app.domain.rtsp.RtspUrlBuilder
import com.dvrviewer.app.player.StreamPlayer
import com.dvrviewer.app.player.StreamPlayerFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FullscreenUiState(
    val settings: DvrSettings = DvrSettings(),
    val currentChannel: ChannelConfig = ChannelConfig(1),
    val allChannels: List<ChannelConfig> = emptyList(),
    val showChannelPicker: Boolean = false,
    val showStatusOverlay: Boolean = true,
    val isMuted: Boolean = false
)

@HiltViewModel
class FullscreenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val settingsRepository: SettingsRepository,
    playerFactory: StreamPlayerFactory
) : ViewModel() {

    private val initialChannel: Int = savedStateHandle.get<Int>("channelNumber") ?: 1

    private val _uiState = MutableStateFlow(FullscreenUiState())
    val uiState: StateFlow<FullscreenUiState> = _uiState.asStateFlow()

    val player: StreamPlayer = playerFactory.create()
    val streamState: StateFlow<StreamState> = player.state

    private var isStarted = false

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val channel = settings.channels.find { it.channelNumber == initialChannel }
                ?: settings.channels.firstOrNull()
                ?: ChannelConfig(1)
            _uiState.update {
                it.copy(
                    settings = settings,
                    currentChannel = channel,
                    allChannels = settings.channels,
                    isMuted = false
                )
            }
            if (isStarted) {
                playCurrentChannel()
            }
        }
    }

    fun onStart() {
        isStarted = true
        if (_uiState.value.settings.ip.isNotBlank() || _uiState.value.currentChannel.customRtspUrl.isNotBlank()) {
            playCurrentChannel()
        }
    }

    fun onStop() {
        isStarted = false
        player.stop()
    }

    fun nextChannel() {
        val list = _uiState.value.allChannels
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.channelNumber == _uiState.value.currentChannel.channelNumber }
        val next = list[(idx + 1) % list.size]
        selectChannel(next)
    }

    fun previousChannel() {
        val list = _uiState.value.allChannels
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.channelNumber == _uiState.value.currentChannel.channelNumber }
        val prev = list[if (idx <= 0) list.lastIndex else idx - 1]
        selectChannel(prev)
    }

    fun selectChannel(channel: ChannelConfig) {
        _uiState.update {
            it.copy(
                currentChannel = channel,
                showChannelPicker = false,
                showStatusOverlay = true
            )
        }
        playCurrentChannel()
    }

    fun toggleChannelPicker(show: Boolean) {
        _uiState.update { it.copy(showChannelPicker = show) }
    }

    fun revealOverlay() {
        _uiState.update { it.copy(showStatusOverlay = true) }
    }

    fun hideOverlay() {
        _uiState.update { it.copy(showStatusOverlay = false) }
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = next, showStatusOverlay = true) }
        player.setMuted(next)
    }

    private fun playCurrentChannel() {
        val st = _uiState.value
        val url = RtspUrlBuilder.build(st.settings, st.currentChannel, st.settings.fullscreenQuality)
        player.play(
            url = url,
            forceTcp = st.settings.forceRtpTcp,
            muted = st.isMuted
        )
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
