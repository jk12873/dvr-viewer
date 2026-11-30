package com.dvrviewer.app.ui.home

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.StreamState
import com.dvrviewer.app.player.StreamPlayer
import com.dvrviewer.app.ui.theme.DvrActionButton
import com.dvrviewer.app.ui.theme.DvrColors
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onOpenChannel: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onStart()
                Lifecycle.Event.ON_STOP -> viewModel.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onStop()
        }
    }

    val tileFocusRequesters = remember(state.currentPage, state.visibleChannels.size) {
        List(state.visibleChannels.size) { FocusRequester() }
    }

    LaunchedEffect(state.currentPage, state.visibleChannels.size) {
        val targetIdx = state.focusedIndexInPage.coerceIn(0, (tileFocusRequesters.size - 1).coerceAtLeast(0))
        if (tileFocusRequesters.isNotEmpty()) {
            delay(60)
            runCatching { tileFocusRequesters[targetIdx].requestFocus() }
        }
    }

    val columns = when {
        state.visibleChannels.size <= 1 -> 1
        state.favoritesOnly -> 2
        state.settings.gridPageSize == 4 -> 2
        else -> 3
    }
    val rows = if (state.visibleChannels.isEmpty()) 1 else {
        (state.visibleChannels.size + columns - 1) / columns
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DvrColors.Background)
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_CHANNEL_UP -> {
                        viewModel.pauseAutoCycleOnUserInput()
                        viewModel.nextPage(wrap = true)
                        true
                    }
                    KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        viewModel.pauseAutoCycleOnUserInput()
                        viewModel.previousPage(wrap = true)
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        viewModel.toggleAutoCycle()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_DPAD_RIGHT,
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_DPAD_CENTER -> {
                        viewModel.pauseAutoCycleOnUserInput()
                        false
                    }
                    else -> false
                }
            }
    ) {
        // Top control bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "DVR Viewer",
                    color = DvrColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (state.favoritesOnly) "Favorites" else "Page ${state.currentPage + 1}/${state.totalPages}",
                    color = DvrColors.Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(DvrColors.Surface, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                if (state.autoCycleEnabled) {
                    Text(
                        text = "AUTO-CYCLE ${state.settings.autoCycleSeconds}s",
                        color = DvrColors.LiveGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color(0x2222C55E), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.hasFavorites) {
                    DvrActionButton(
                        label = if (state.favoritesOnly) "★ Favorites" else "Favorites",
                        onClick = viewModel::toggleFavoritesOnly,
                        isPrimary = state.favoritesOnly
                    )
                }
                if (state.totalPages > 1 && !state.favoritesOnly) {
                    DvrActionButton(
                        label = "◀ Prev",
                        onClick = { viewModel.previousPage(wrap = true) }
                    )
                    DvrActionButton(
                        label = "Next ▶",
                        onClick = { viewModel.nextPage(wrap = true) }
                    )
                    DvrActionButton(
                        label = if (state.autoCycleEnabled) "Pause Cycle" else "Auto Cycle",
                        onClick = viewModel::toggleAutoCycle,
                        isPrimary = state.autoCycleEnabled
                    )
                }
                DvrActionButton(
                    label = "Refresh",
                    onClick = viewModel::refreshVisiblePage
                )
                DvrActionButton(
                    label = "Settings",
                    onClick = onOpenSettings
                )
            }
        }

        // Camera Grid
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0 until columns) {
                        val idx = r * columns + c
                        if (idx < state.visibleChannels.size) {
                            val channel = state.visibleChannels[idx]
                            val player = state.players[channel.channelNumber]
                            CameraGridTile(
                                channel = channel,
                                player = player,
                                focusRequester = tileFocusRequesters[idx],
                                isLeftEdge = (c == 0),
                                isRightEdge = (c == columns - 1 || idx == state.visibleChannels.lastIndex),
                                canPage = state.totalPages > 1 && !state.favoritesOnly,
                                onFocused = { viewModel.updateFocusedIndex(idx) },
                                onSelect = { onOpenChannel(channel.channelNumber) },
                                onEdgeLeft = { viewModel.previousPage(wrap = true) },
                                onEdgeRight = { viewModel.nextPage(wrap = true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraGridTile(
    channel: ChannelConfig,
    player: StreamPlayer?,
    focusRequester: FocusRequester,
    isLeftEdge: Boolean,
    isRightEdge: Boolean,
    canPage: Boolean,
    onFocused: () -> Unit,
    onSelect: () -> Unit,
    onEdgeLeft: () -> Unit,
    onEdgeRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val streamState by (player?.state?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(StreamState.Idle) })

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black)
            .border(
                BorderStroke(
                    width = if (focused) 3.dp else 1.dp,
                    color = if (focused) DvrColors.Accent else Color(0x28FFFFFF)
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .focusRequester(focusRequester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .onKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (keyEvent.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        onSelect()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (canPage && isLeftEdge) {
                            onEdgeLeft()
                            true
                        } else {
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (canPage && isRightEdge) {
                            onEdgeRight()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
            .focusable()
    ) {
        if (player != null) {
            key(channel.channelNumber, player) {
                AndroidView(
                    factory = { ctx -> player.createPlayerView(ctx) },
                    update = { view -> player.attachView(view) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top-left label & live dot
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .background(Color(0x99000000), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val dotColor = when (streamState) {
                is StreamState.Playing -> DvrColors.LiveGreen
                is StreamState.Connecting, is StreamState.Reconnecting -> DvrColors.ReconnectAmber
                is StreamState.Error -> DvrColors.ErrorRed
                is StreamState.Idle -> DvrColors.TextSecondary
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(dotColor, CircleShape)
            )
            Text(
                text = if (channel.isFavorite) "★ ${channel.name}" else channel.name,
                color = DvrColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Status overlay when not playing
        when (val st = streamState) {
            is StreamState.Connecting -> {
                StatusPill(
                    text = "Connecting...",
                    color = DvrColors.ReconnectAmber,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is StreamState.Reconnecting -> {
                StatusPill(
                    text = "Reconnecting (${st.attempt})...",
                    color = DvrColors.ReconnectAmber,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is StreamState.Error -> {
                StatusPill(
                    text = st.message,
                    color = DvrColors.ErrorRed,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier
            .background(Color(0xCC0A0D12), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}
