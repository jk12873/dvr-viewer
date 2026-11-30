package com.dvrviewer.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.StreamQuality
import com.dvrviewer.app.ui.theme.DvrActionButton
import com.dvrviewer.app.ui.theme.DvrColors
import com.dvrviewer.app.ui.theme.EngineeredFooter
import com.dvrviewer.app.ui.theme.TvTextField

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onCredentialsCleared: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val editing = state.editingChannel
    if (editing != null) {
        ChannelEditOverlay(
            channel = editing,
            onSave = { name, url, fav ->
                viewModel.saveChannelEdit(editing.channelNumber, name, url, fav)
            },
            onCancel = viewModel::cancelEditingChannel
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DvrColors.Background)
            .padding(horizontal = 48.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Settings",
                    color = DvrColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                state.savedNotice?.let {
                    Text(text = it, color = DvrColors.LiveGreen, fontSize = 13.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DvrActionButton(
                    label = "Clear Credentials",
                    onClick = { viewModel.clearCredentials(onCredentialsCleared) }
                )
                DvrActionButton(label = "Cancel", onClick = onBack)
                DvrActionButton(
                    label = "Save & Return",
                    onClick = { viewModel.saveAll(onBack) },
                    isPrimary = true
                )
            }
        }

        // DVR Connection
        SectionTitle("DVR Connection")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvTextField(
                label = "DVR IP",
                value = state.ip,
                onValueChange = viewModel::updateIp,
                keyboardType = KeyboardType.Uri,
                modifier = Modifier.weight(2f)
            )
            TvTextField(
                label = "RTSP Port",
                value = state.port,
                onValueChange = viewModel::updatePort,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
            TvTextField(
                label = "Username",
                value = state.username,
                onValueChange = viewModel::updateUsername,
                modifier = Modifier.weight(1f)
            )
            TvTextField(
                label = "Password",
                value = state.password,
                onValueChange = viewModel::updatePassword,
                isPassword = true,
                modifier = Modifier.weight(1f)
            )
        }

        // Layout & Stream Preferences
        SectionTitle("Grid & Stream Options")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Total Channels", color = DvrColors.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 8, 16).forEach { count ->
                        DvrActionButton(
                            label = "$count ch",
                            onClick = { viewModel.updateChannelCount(count) },
                            isPrimary = state.channelCount == count
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Cameras per Page", color = DvrColors.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 9).forEach { size ->
                        DvrActionButton(
                            label = "$size",
                            onClick = { viewModel.updateGridPageSize(size) },
                            isPrimary = state.gridPageSize == size
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Auto-Cycle Interval", color = DvrColors.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 30, 60).forEach { sec ->
                        DvrActionButton(
                            label = "${sec}s",
                            onClick = { viewModel.updateAutoCycleSeconds(sec) },
                            isPrimary = state.autoCycleSeconds == sec
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Grid Stream Quality", color = DvrColors.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StreamQuality.entries.forEach { q ->
                        DvrActionButton(
                            label = q.label,
                            onClick = { viewModel.updateGridQuality(q) },
                            isPrimary = state.gridQuality == q
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Fullscreen Stream Quality", color = DvrColors.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StreamQuality.entries.forEach { q ->
                        DvrActionButton(
                            label = q.label,
                            onClick = { viewModel.updateFullscreenQuality(q) },
                            isPrimary = state.fullscreenQuality == q
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DvrActionButton(
                label = if (state.forceRtpTcp) "Force RTP over TCP: ON" else "Force RTP over TCP: OFF",
                onClick = viewModel::toggleForceTcp,
                isPrimary = state.forceRtpTcp
            )
            DvrActionButton(
                label = if (state.muteGridAudio) "Grid Audio: Muted" else "Grid Audio: On",
                onClick = viewModel::toggleMuteGrid,
                isPrimary = state.muteGridAudio
            )
        }

        // Channel Rename / Favorite / Custom RTSP URL
        SectionTitle("Channels (Rename, Pin Favorite, Custom RTSP URL)")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.channels.forEach { ch ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DvrColors.Surface, RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ch ${ch.channelNumber}: ${ch.name}",
                            color = DvrColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (ch.customRtspUrl.isNotEmpty()) {
                            Text(
                                text = "Custom URL configured",
                                color = DvrColors.Accent,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DvrActionButton(
                            label = if (ch.isFavorite) "★ Pinned" else "☆ Pin",
                            onClick = { viewModel.toggleFavorite(ch.channelNumber) },
                            isPrimary = ch.isFavorite
                        )
                        DvrActionButton(
                            label = "Edit",
                            onClick = { viewModel.startEditingChannel(ch) }
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        }
        EngineeredFooter(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
        )
    }
}

@Composable
private fun ChannelEditOverlay(
    channel: ChannelConfig,
    onSave: (String, String, Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember(channel.channelNumber) { mutableStateOf(channel.name) }
    var customUrl by remember(channel.channelNumber) { mutableStateOf(channel.customRtspUrl) }
    var isFav by remember(channel.channelNumber) { mutableStateOf(channel.isFavorite) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DvrColors.Background)
            .padding(horizontal = 80.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Edit Channel ${channel.channelNumber}",
            color = DvrColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        TvTextField(
            label = "Channel Name",
            value = name,
            onValueChange = { name = it },
            placeholder = "Camera ${channel.channelNumber}"
        )

        TvTextField(
            label = "Custom RTSP URL Override (optional, leave blank to use DVR settings)",
            value = customUrl,
            onValueChange = { customUrl = it },
            placeholder = "rtsp://..."
        )

        DvrActionButton(
            label = if (isFav) "★ Favorite Camera (Pinned)" else "☆ Pin as Favorite Camera",
            onClick = { isFav = !isFav },
            isPrimary = isFav
        )

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            DvrActionButton(label = "Cancel", onClick = onCancel)
            DvrActionButton(
                label = "Save Channel",
                onClick = { onSave(name, customUrl, isFav) },
                isPrimary = true
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = DvrColors.Accent,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 6.dp)
    )
}
