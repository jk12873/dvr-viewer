package com.dvrviewer.app.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvrviewer.app.data.SettingsRepository
import com.dvrviewer.app.domain.model.StreamState
import com.dvrviewer.app.domain.rtsp.RtspUrlBuilder
import com.dvrviewer.app.player.StreamPlayer
import com.dvrviewer.app.player.StreamPlayerFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SetupUiState(
    val ip: String = "",
    val port: String = "554",
    val username: String = "admin",
    val password: String = "",
    val channelCount: Int = 8,
    val testStatus: TestConnectionStatus = TestConnectionStatus.Idle,
    val isSaving: Boolean = false
)

sealed interface TestConnectionStatus {
    data object Idle : TestConnectionStatus
    data object Testing : TestConnectionStatus
    data class Success(val message: String) : TestConnectionStatus
    data class Failure(val message: String) : TestConnectionStatus
}

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val playerFactory: StreamPlayerFactory
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    val testPlayer: StreamPlayer = playerFactory.create()
    private var testJob: Job? = null

    init {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            if (current.ip.isNotBlank()) {
                _uiState.update {
                    it.copy(
                        ip = current.ip,
                        port = current.port.toString(),
                        username = current.username,
                        password = current.password,
                        channelCount = current.channelCount
                    )
                }
            }
        }
    }

    fun updateIp(ip: String) = _uiState.update { it.copy(ip = ip, testStatus = TestConnectionStatus.Idle) }
    fun updatePort(port: String) = _uiState.update { it.copy(port = port.filter { ch -> ch.isDigit() }) }
    fun updateUsername(user: String) = _uiState.update { it.copy(username = user) }
    fun updatePassword(pass: String) = _uiState.update { it.copy(password = pass) }
    fun updateChannelCount(count: Int) = _uiState.update { it.copy(channelCount = count) }

    fun testConnection() {
        val state = _uiState.value
        val ip = state.ip.trim()
        val port = state.port.toIntOrNull() ?: 554
        if (ip.isEmpty()) {
            _uiState.update { it.copy(testStatus = TestConnectionStatus.Failure("Enter DVR IP address first.")) }
            return
        }

        val url = RtspUrlBuilder.buildDahuaUrl(
            ip = ip,
            port = port,
            username = state.username,
            password = state.password,
            channelNumber = 1,
            subtype = 1
        )

        testJob?.cancel()
        testJob = viewModelScope.launch {
            _uiState.update { it.copy(testStatus = TestConnectionStatus.Testing) }
            testPlayer.play(url = url, forceTcp = true, muted = true)

            val timeoutJob = launch {
                delay(10_000L)
                if (_uiState.value.testStatus is TestConnectionStatus.Testing) {
                    testPlayer.stop()
                    _uiState.update {
                        it.copy(
                            testStatus = TestConnectionStatus.Failure(
                                "Timed out connecting to $ip:$port. Check DVR IP, RTSP port 554, and Wi-Fi."
                            )
                        )
                    }
                }
            }

            testPlayer.state.collect { streamState ->
                when (streamState) {
                    is StreamState.Playing -> {
                        timeoutJob.cancel()
                        _uiState.update {
                            it.copy(testStatus = TestConnectionStatus.Success("Connected! Channel 1 is streaming."))
                        }
                    }
                    is StreamState.Error -> {
                        timeoutJob.cancel()
                        _uiState.update {
                            it.copy(testStatus = TestConnectionStatus.Failure(streamState.message))
                        }
                    }
                    is StreamState.Reconnecting -> {
                        if (streamState.attempt >= 2) {
                            timeoutJob.cancel()
                            testPlayer.stop()
                            _uiState.update {
                                it.copy(
                                    testStatus = TestConnectionStatus.Failure(
                                        "Connection failed (${streamState.reason}). Verify IP, username, password, and RTSP port."
                                    )
                                )
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun saveAndContinue(onSaved: () -> Unit) {
        val state = _uiState.value
        val ip = state.ip.trim()
        if (ip.isEmpty()) {
            _uiState.update { it.copy(testStatus = TestConnectionStatus.Failure("Enter DVR IP address to continue.")) }
            return
        }
        val port = state.port.toIntOrNull()?.takeIf { it in 1..65535 } ?: 554

        testJob?.cancel()
        testPlayer.stop()

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            settingsRepository.saveConnection(
                ip = ip,
                port = port,
                username = state.username,
                password = state.password,
                channelCount = state.channelCount
            )
            _uiState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    override fun onCleared() {
        testJob?.cancel()
        testPlayer.release()
        super.onCleared()
    }
}
