package com.dvrviewer.app.domain.model

enum class StreamQuality(val subtype: Int, val label: String) {
    MAIN(subtype = 0, label = "Main (HD)"),
    SUB(subtype = 1, label = "Sub (Low bandwidth)")
}

data class ChannelConfig(
    val channelNumber: Int,
    val name: String = "Camera $channelNumber",
    val customRtspUrl: String = "",
    val isFavorite: Boolean = false
)

data class DvrSettings(
    val isConfigured: Boolean = false,
    val ip: String = "",
    val port: Int = 554,
    val username: String = "admin",
    val password: String = "",
    val channelCount: Int = 8,
    val gridPageSize: Int = 4, // 4 (2x2), 6 (3x2), or 9 (3x3)
    val gridQuality: StreamQuality = StreamQuality.SUB,
    val fullscreenQuality: StreamQuality = StreamQuality.MAIN,
    val forceRtpTcp: Boolean = true,
    val muteGridAudio: Boolean = true,
    val autoCycleSeconds: Int = 15,
    val channels: List<ChannelConfig> = defaultChannels(8)
) {
    companion object {
        fun defaultChannels(count: Int): List<ChannelConfig> =
            (1..count).map { ChannelConfig(channelNumber = it) }
    }
}

sealed interface StreamState {
    data object Idle : StreamState
    data object Connecting : StreamState
    data object Playing : StreamState
    data class Reconnecting(val attempt: Int, val nextDelayMs: Long, val reason: String) : StreamState
    data class Error(val message: String, val isHevcUnsupported: Boolean = false) : StreamState
}
