package com.dvrviewer.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvrviewer.app.data.SettingsRepository
import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.DvrSettings
import com.dvrviewer.app.domain.rtsp.RtspUrlBuilder
import com.dvrviewer.app.player.StreamPlayer
import com.dvrviewer.app.player.StreamPlayerFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.ceil

data class HomeUiState(
    val settings: DvrSettings = DvrSettings(),
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val visibleChannels: List<ChannelConfig> = emptyList(),
    val favoritesOnly: Boolean = false,
    val hasFavorites: Boolean = false,
    val autoCycleEnabled: Boolean = false,
    val focusedIndexInPage: Int = 0,
    val players: Map<Int, StreamPlayer> = emptyMap()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val playerFactory: StreamPlayerFactory
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val activePlayers = mutableMapOf<Int, StreamPlayer>()
    private var staggerJob: Job? = null
    private var autoCycleJob: Job? = null
    private var isStarted = false

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { current ->
                    computePageState(current.copy(settings = settings))
                }
                if (isStarted) {
                    syncActivePlayers()
                }
            }
        }
    }

    fun onStart() {
        isStarted = true
        syncActivePlayers()
        restartAutoCycleIfNeeded()
    }

    fun onStop() {
        isStarted = false
        staggerJob?.cancel()
        autoCycleJob?.cancel()
        releaseAllPlayers()
    }

    fun nextPage(wrap: Boolean = true) {
        val state = _uiState.value
        if (state.totalPages <= 1) return
        val next = if (state.currentPage + 1 < state.totalPages) {
            state.currentPage + 1
        } else if (wrap) {
            0
        } else {
            return
        }
        setPage(next, focusIndex = 0)
    }

    fun previousPage(wrap: Boolean = true) {
        val state = _uiState.value
        if (state.totalPages <= 1) return
        val prev = if (state.currentPage > 0) {
            state.currentPage - 1
        } else if (wrap) {
            state.totalPages - 1
        } else {
            return
        }
        setPage(prev, focusIndex = 0)
    }

    fun setPage(page: Int, focusIndex: Int = 0) {
        _uiState.update { current ->
            val clampedPage = page.coerceIn(0, (current.totalPages - 1).coerceAtLeast(0))
            computePageState(
                current.copy(
                    currentPage = clampedPage,
                    focusedIndexInPage = focusIndex
                )
            )
        }
        if (isStarted) {
            refreshVisiblePage()
        }
    }

    fun refreshVisiblePage() {
        if (!isStarted) return
        staggerJob?.cancel()
        releaseAllPlayers()
        syncActivePlayers()
    }

    fun updateFocusedIndex(indexInPage: Int) {
        _uiState.update { it.copy(focusedIndexInPage = indexInPage) }
    }

    fun toggleFavoritesOnly() {
        _uiState.update { current ->
            val nextFav = !current.favoritesOnly
            computePageState(
                current.copy(
                    favoritesOnly = nextFav,
                    currentPage = 0,
                    focusedIndexInPage = 0,
                    autoCycleEnabled = if (nextFav) false else current.autoCycleEnabled
                )
            )
        }
        if (isStarted) {
            syncActivePlayers()
            restartAutoCycleIfNeeded()
        }
    }

    fun toggleAutoCycle() {
        _uiState.update { it.copy(autoCycleEnabled = !it.autoCycleEnabled) }
        restartAutoCycleIfNeeded()
    }

    fun pauseAutoCycleOnUserInput() {
        if (_uiState.value.autoCycleEnabled) {
            _uiState.update { it.copy(autoCycleEnabled = false) }
            autoCycleJob?.cancel()
        }
    }

    private fun restartAutoCycleIfNeeded() {
        autoCycleJob?.cancel()
        val state = _uiState.value
        if (!isStarted || !state.autoCycleEnabled || state.totalPages <= 1) return

        val intervalMs = (state.settings.autoCycleSeconds.coerceAtLeast(5)) * 1_000L
        autoCycleJob = viewModelScope.launch {
            while (true) {
                delay(intervalMs)
                if (_uiState.value.autoCycleEnabled && _uiState.value.totalPages > 1) {
                    nextPage(wrap = true)
                } else {
                    break
                }
            }
        }
    }

    private fun computePageState(state: HomeUiState): HomeUiState {
        val allChannels = state.settings.channels
        val favChannels = allChannels.filter { it.isFavorite }.take(4)
        val hasFavorites = favChannels.isNotEmpty()
        val useFavorites = state.favoritesOnly && hasFavorites

        val sourceList = if (useFavorites) favChannels else allChannels
        val pageSize = if (useFavorites) 4 else state.settings.gridPageSize.coerceIn(4, 9)
        val totalPages = if (sourceList.isEmpty()) 1 else ceil(sourceList.size / pageSize.toDouble()).toInt()
        val safePage = state.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        val from = safePage * pageSize
        val to = (from + pageSize).coerceAtMost(sourceList.size)
        val visible = if (from < to) sourceList.subList(from, to) else emptyList()
        val safeFocus = state.focusedIndexInPage.coerceIn(0, (visible.size - 1).coerceAtLeast(0))

        return state.copy(
            favoritesOnly = useFavorites,
            hasFavorites = hasFavorites,
            currentPage = safePage,
            totalPages = totalPages,
            visibleChannels = visible,
            focusedIndexInPage = safeFocus
        )
    }

    private fun syncActivePlayers() {
        val state = _uiState.value
        val settings = state.settings
        val visible = state.visibleChannels
        val visibleIds = visible.map { it.channelNumber }.toSet()

        // Release players that are no longer on the visible page immediately
        val toRemove = activePlayers.keys.filter { it !in visibleIds }
        toRemove.forEach { ch ->
            activePlayers.remove(ch)?.release()
        }

        // Create players for newly visible channels
        val toStart = mutableListOf<Pair<ChannelConfig, StreamPlayer>>()
        visible.forEach { ch ->
            val existing = activePlayers[ch.channelNumber]
            if (existing == null) {
                val created = playerFactory.create()
                activePlayers[ch.channelNumber] = created
                toStart.add(ch to created)
            } else {
                existing.setMuted(settings.muteGridAudio)
            }
        }

        _uiState.update { it.copy(players = activePlayers.toMap()) }

        // Stagger RTSP starts slightly to avoid overloading the DVR's concurrent connection handler
        staggerJob?.cancel()
        if (toStart.isNotEmpty()) {
            staggerJob = viewModelScope.launch {
                toStart.forEachIndexed { idx, (channel, player) ->
                    if (idx > 0) delay(STAGGER_DELAY_MS)
                    val url = RtspUrlBuilder.build(settings, channel, settings.gridQuality)
                    player.play(
                        url = url,
                        forceTcp = settings.forceRtpTcp,
                        muted = settings.muteGridAudio
                    )
                }
            }
        }
    }

    private fun releaseAllPlayers() {
        activePlayers.values.forEach { it.release() }
        activePlayers.clear()
        _uiState.update { it.copy(players = emptyMap()) }
    }

    override fun onCleared() {
        onStop()
        super.onCleared()
    }

    companion object {
        private const val STAGGER_DELAY_MS = 200L
    }
}
