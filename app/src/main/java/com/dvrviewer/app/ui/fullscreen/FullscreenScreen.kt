package com.dvrviewer.app.ui.fullscreen

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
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
import com.dvrviewer.app.domain.model.StreamState
import com.dvrviewer.app.ui.theme.DvrActionButton
import com.dvrviewer.app.ui.theme.DvrColors
import kotlinx.coroutines.delay

@Composable
fun FullscreenScreen(
    onBack: () -> Unit,
    viewModel: FullscreenViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val streamState by viewModel.streamState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val rootFocus = remember { FocusRequester() }

    BackHandler {
        if (state.showChannelPicker) {
            viewModel.toggleChannelPicker(false)
        } else {
            onBack()
        }
    }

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

    LaunchedEffect(state.showChannelPicker) {
        if (!state.showChannelPicker) {
            delay(50)
            runCatching { rootFocus.requestFocus() }
        }
    }

    // Auto-hide top status overlay after 3s once Playing
    LaunchedEffect(state.showStatusOverlay, state.currentChannel.channelNumber, streamState) {
        if (state.showStatusOverlay && streamState is StreamState.Playing) {
            delay(3_000L)
            viewModel.hideOverlay()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .onKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (state.showChannelPicker) {
                    if (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                        viewModel.toggleChannelPicker(false)
                        return@onKeyEvent true
                    }
                    return@onKeyEvent false
                }
                when (keyEvent.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_RIGHT,
                    KeyEvent.KEYCODE_CHANNEL_UP -> {
                        viewModel.nextChannel()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        viewModel.previousChannel()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        viewModel.toggleChannelPicker(true)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        viewModel.revealOverlay()
                        true
                    }
                    KeyEvent.KEYCODE_VOLUME_MUTE,
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        viewModel.toggleMute()
                        true
                    }
                    else -> false
                }
            }
            .focusable()
    ) {
        AndroidView(
            factory = { ctx -> viewModel.player.createPlayerView(ctx) },
            modifier = Modifier.fillMaxSize()
        )

        // Auto-hiding status overlay
        AnimatedVisibility(
            visible = state.showStatusOverlay || streamState !is StreamState.Playing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .background(Color(0xCC0A0D12), RoundedCornerShape(10.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val (statusText, statusColor) = when (val st = streamState) {
                    is StreamState.Playing -> "LIVE · ${state.settings.fullscreenQuality.label}" to DvrColors.LiveGreen
                    is StreamState.Connecting -> "Connecting..." to DvrColors.ReconnectAmber
                    is StreamState.Reconnecting -> "Reconnecting (${st.attempt})..." to DvrColors.ReconnectAmber
                    is StreamState.Error -> st.message to DvrColors.ErrorRed
                    is StreamState.Idle -> "Idle" to DvrColors.TextSecondary
                }

                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(statusColor, CircleShape)
                )
                Column {
                    Text(
                        text = state.currentChannel.name,
                        color = DvrColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$statusText  ·  ◀/▶ Switch  ·  ▲ Channels",
                        color = statusColor,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Up-key channel picker overlay
        AnimatedVisibility(
            visible = state.showChannelPicker,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xE60A0D12))
                    .padding(vertical = 18.dp, horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jump to Channel",
                        color = DvrColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    DvrActionButton(
                        label = if (state.isMuted) "Unmute Audio" else "Mute Audio",
                        onClick = viewModel::toggleMute
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.allChannels, key = { it.channelNumber }) { ch ->
                        val isCurrent = ch.channelNumber == state.currentChannel.channelNumber
                        DvrActionButton(
                            label = if (ch.isFavorite) "★ ${ch.name}" else ch.name,
                            onClick = { viewModel.selectChannel(ch) },
                            isPrimary = isCurrent
                        )
                    }
                }
            }
        }
    }
}
