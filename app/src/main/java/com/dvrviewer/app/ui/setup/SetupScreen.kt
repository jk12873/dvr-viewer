package com.dvrviewer.app.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dvrviewer.app.ui.theme.DvrActionButton
import com.dvrviewer.app.ui.theme.DvrColors
import com.dvrviewer.app.ui.theme.EngineeredFooter
import com.dvrviewer.app.ui.theme.TvTextField

@Composable
fun SetupScreen(
    onSetupComplete: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(DvrColors.Background)
            .padding(horizontal = 48.dp, vertical = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(36.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.2f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "DVR Viewer Setup",
                color = DvrColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Connect your CP Plus / Dahua DVR over local RTSP.",
                color = DvrColors.TextSecondary,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvTextField(
                    label = "DVR IP Address",
                    value = state.ip,
                    onValueChange = viewModel::updateIp,
                    placeholder = "192.168.1.100",
                    keyboardType = KeyboardType.Uri,
                    modifier = Modifier.weight(2f)
                )
                TvTextField(
                    label = "RTSP Port",
                    value = state.port,
                    onValueChange = viewModel::updatePort,
                    placeholder = "554",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvTextField(
                    label = "Username",
                    value = state.username,
                    onValueChange = viewModel::updateUsername,
                    placeholder = "admin",
                    modifier = Modifier.weight(1f)
                )
                TvTextField(
                    label = "Password",
                    value = state.password,
                    onValueChange = viewModel::updatePassword,
                    isPassword = true,
                    placeholder = "••••••",
                    modifier = Modifier.weight(1f)
                )
            }

            Column {
                Text(
                    text = "Number of Channels",
                    color = DvrColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(4, 8, 16).forEach { count ->
                        val selected = state.channelCount == count
                        DvrActionButton(
                            label = if (selected) "✓ $count ch" else "$count ch",
                            onClick = { viewModel.updateChannelCount(count) },
                            isPrimary = selected
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DvrActionButton(
                    label = if (state.testStatus is TestConnectionStatus.Testing) "Testing..." else "Test Connection",
                    onClick = viewModel::testConnection,
                    enabled = state.testStatus !is TestConnectionStatus.Testing
                )
                DvrActionButton(
                    label = if (state.isSaving) "Saving..." else "Save & Open Grid",
                    onClick = { viewModel.saveAndContinue(onSetupComplete) },
                    isPrimary = true,
                    enabled = !state.isSaving
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            EngineeredFooter()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx -> viewModel.testPlayer.createPlayerView(ctx) },
                    modifier = Modifier.fillMaxSize()
                )
                if (state.testStatus is TestConnectionStatus.Idle) {
                    Text(
                        text = "Channel 1 Preview\nPress \"Test Connection\" to verify",
                        color = DvrColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (val status = state.testStatus) {
                is TestConnectionStatus.Idle -> Unit
                is TestConnectionStatus.Testing -> {
                    Text(
                        text = "Connecting to Channel 1...",
                        color = DvrColors.ReconnectAmber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                is TestConnectionStatus.Success -> {
                    Text(
                        text = status.message,
                        color = DvrColors.LiveGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                is TestConnectionStatus.Failure -> {
                    Text(
                        text = status.message,
                        color = DvrColors.ErrorRed,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
