package com.dvrviewer.app.player

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build

object CodecSupport {

    fun hasHardwareHevcDecoder(): Boolean {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        return codecs.any { info ->
            !info.isEncoder &&
                info.supportedTypes.any { it.equals("video/hevc", ignoreCase = true) } &&
                isHardwareAccelerated(info)
        }
    }

    private fun isHardwareAccelerated(info: MediaCodecInfo): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            info.isHardwareAccelerated
        } else {
            val name = info.name.lowercase()
            !name.startsWith("omx.google.") && !name.startsWith("c2.android.")
        }
    }
}
