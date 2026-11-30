package com.dvrviewer.app.player

import android.content.Context
import android.view.View
import com.dvrviewer.app.domain.model.StreamState
import kotlinx.coroutines.flow.StateFlow

/**
 * Abstraction over the RTSP video player so ExoPlayer can be swapped for libVLC later
 * without changing UI or ViewModel code.
 */
interface StreamPlayer {
    val state: StateFlow<StreamState>
    val isMuted: StateFlow<Boolean>

    fun createPlayerView(context: Context): View
    fun attachView(view: View)
    fun play(url: String, forceTcp: Boolean, muted: Boolean)
    fun setMuted(muted: Boolean)
    fun stop()
    fun release()
}

interface StreamPlayerFactory {
    fun create(): StreamPlayer
}
