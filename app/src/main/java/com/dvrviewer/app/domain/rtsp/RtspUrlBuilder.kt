package com.dvrviewer.app.domain.rtsp

import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.DvrSettings
import com.dvrviewer.app.domain.model.StreamQuality
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object RtspUrlBuilder {

    fun build(
        settings: DvrSettings,
        channel: ChannelConfig,
        quality: StreamQuality
    ): String {
        val custom = channel.customRtspUrl.trim()
        if (custom.isNotEmpty()) {
            return custom
        }
        return buildDahuaUrl(
            ip = settings.ip.trim(),
            port = settings.port,
            username = settings.username,
            password = settings.password,
            channelNumber = channel.channelNumber,
            subtype = quality.subtype
        )
    }

    fun buildDahuaUrl(
        ip: String,
        port: Int,
        username: String,
        password: String,
        channelNumber: Int,
        subtype: Int
    ): String {
        val cleanIp = ip.trim()
        val auth = if (username.isNotEmpty() || password.isNotEmpty()) {
            val encodedUser = encodeComponent(username)
            val encodedPass = encodeComponent(password)
            "$encodedUser:$encodedPass@"
        } else {
            ""
        }
        return "rtsp://$auth$cleanIp:$port/cam/realmonitor?channel=$channelNumber&subtype=$subtype"
    }

    /**
     * Percent-encodes userinfo components per RFC 3986 (spaces as %20 instead of '+').
     */
    fun encodeComponent(value: String): String {
        if (value.isEmpty()) return ""
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
    }

    /**
     * Redacts credentials before logging or displaying diagnostics.
     */
    fun redact(url: String): String {
        val schemeEnd = url.indexOf("://")
        if (schemeEnd == -1) return url
        val atIdx = url.indexOf('@', startIndex = schemeEnd + 3)
        if (atIdx == -1) return url
        return url.substring(0, schemeEnd + 3) + "***:***" + url.substring(atIdx)
    }
}
