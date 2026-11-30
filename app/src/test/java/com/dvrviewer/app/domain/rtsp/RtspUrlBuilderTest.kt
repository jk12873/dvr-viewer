package com.dvrviewer.app.domain.rtsp

import com.dvrviewer.app.domain.model.ChannelConfig
import com.dvrviewer.app.domain.model.DvrSettings
import com.dvrviewer.app.domain.model.StreamQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class RtspUrlBuilderTest {

    @Test
    fun buildsMainAndSubStreamUrls() {
        val settings = DvrSettings(
            ip = "192.168.1.100",
            port = 554,
            username = "admin",
            password = "password123"
        )
        val channel = ChannelConfig(channelNumber = 3)

        assertEquals(
            "rtsp://admin:password123@192.168.1.100:554/cam/realmonitor?channel=3&subtype=0",
            RtspUrlBuilder.build(settings, channel, StreamQuality.MAIN)
        )
        assertEquals(
            "rtsp://admin:password123@192.168.1.100:554/cam/realmonitor?channel=3&subtype=1",
            RtspUrlBuilder.build(settings, channel, StreamQuality.SUB)
        )
    }

    @Test
    fun urlEncodesSpecialCharactersInCredentials() {
        val settings = DvrSettings(
            ip = "192.168.1.100",
            port = 554,
            username = "admin user",
            password = "Test@1234#&%"
        )
        val channel = ChannelConfig(channelNumber = 1)

        val url = RtspUrlBuilder.build(settings, channel, StreamQuality.SUB)
        assertEquals(
            "rtsp://admin%20user:Test%401234%23%26%25@192.168.1.100:554/cam/realmonitor?channel=1&subtype=1",
            url
        )
    }

    @Test
    fun usesCustomRtspUrlOverrideWhenProvided() {
        val settings = DvrSettings(
            ip = "192.168.1.100",
            port = 554,
            username = "admin",
            password = "secret"
        )
        val custom = "rtsp://192.168.1.101:8554/live/ch5"
        val channel = ChannelConfig(channelNumber = 5, customRtspUrl = custom)

        assertEquals(custom, RtspUrlBuilder.build(settings, channel, StreamQuality.MAIN))
        assertEquals(custom, RtspUrlBuilder.build(settings, channel, StreamQuality.SUB))
    }

    @Test
    fun redactsCredentialsBeforeLogging() {
        val raw = "rtsp://admin:Test%401234@192.168.1.100:554/cam/realmonitor?channel=1&subtype=0"
        assertEquals(
            "rtsp://***:***@192.168.1.100:554/cam/realmonitor?channel=1&subtype=0",
            RtspUrlBuilder.redact(raw)
        )
    }
}
