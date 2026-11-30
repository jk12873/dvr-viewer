package com.dvrviewer.app.player

import android.content.Context
import android.util.Log
import android.view.View
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecRenderer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.dvrviewer.app.domain.model.StreamState
import com.dvrviewer.app.domain.rtsp.ReconnectPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class ExoStreamPlayer(
    private val appContext: Context
) : StreamPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val reconnectPolicy = ReconnectPolicy()

    private val _state = MutableStateFlow<StreamState>(StreamState.Idle)
    override val state: StateFlow<StreamState> = _state.asStateFlow()

    private val _isMuted = MutableStateFlow(true)
    override val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private var player: ExoPlayer? = null
    private var attachedView: PlayerView? = null
    private var reconnectJob: Job? = null
    private var authProxy: RtspAuthProxy? = null

    private var currentUrl: String? = null
    private var currentForceTcp: Boolean = true
    private var released = false

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    if (_state.value !is StreamState.Reconnecting) {
                        _state.value = StreamState.Connecting
                    }
                }
                Player.STATE_READY -> {
                    reconnectPolicy.reset()
                    _state.value = StreamState.Playing
                }
                Player.STATE_ENDED -> {
                    scheduleReconnect("Stream ended")
                }
                Player.STATE_IDLE -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val parsedHost = currentUrl?.let { android.net.Uri.parse(it).host }
            val parsedPort = currentUrl?.let { android.net.Uri.parse(it).port }
            Log.w(TAG, "RTSP playback error code=${error.errorCodeName} host=$parsedHost port=$parsedPort cause=${error.cause?.javaClass?.simpleName}:${error.cause?.message}")
            error.cause?.printStackTrace()
            if (isHevcDecoderFailure(error) && !CodecSupport.hasHardwareHevcDecoder()) {
                _state.value = StreamState.Error(
                    message = "HEVC (H.265) hardware decoder not supported on this TV. Switch the DVR stream to H.264 in DVR settings.",
                    isHevcUnsupported = true
                )
                return
            }
            val reason = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Network timeout"
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE -> "Stream rejected"
                else -> error.errorCodeName
            }
            scheduleReconnect(reason)
        }
    }

    override fun createPlayerView(context: Context): View {
        val playerView = PlayerView(context).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
            setKeepContentOnPlayerReset(false)
            isFocusable = false
            isFocusableInTouchMode = false
        }
        attachedView = playerView
        player?.let { playerView.player = it }
        return playerView
    }

    override fun attachView(view: View) {
        val pv = view as? PlayerView ?: return
        if (attachedView !== pv) {
            attachedView?.player = null
            attachedView = pv
        }
        player?.let {
            if (pv.player !== it) {
                pv.player = it
            }
        }
    }

    override fun play(url: String, forceTcp: Boolean, muted: Boolean) {
        if (released) return
        reconnectJob?.cancel()
        reconnectPolicy.reset()

        currentUrl = url
        currentForceTcp = forceTcp
        _isMuted.value = muted

        startPlayback(url, forceTcp, muted)
    }

    private fun startPlayback(url: String, forceTcp: Boolean, muted: Boolean) {
        if (released) return
        _state.value = StreamState.Connecting

        authProxy?.stop()
        authProxy = RtspAuthProxy.createIfNeeded(url)
        val effectiveUrl = authProxy?.start() ?: url

        val exo = ensurePlayer()
        exo.volume = if (muted) 0f else 1f

        val mediaSource = RtspMediaSource.Factory()
            .setForceUseRtpTcp(forceTcp)
            .setTimeoutMs(8_000L)
            .createMediaSource(MediaItem.fromUri(effectiveUrl))

        exo.setMediaSource(mediaSource)
        exo.prepare()
        exo.playWhenReady = true
    }

    private fun scheduleReconnect(reason: String) {
        if (released) return
        val url = currentUrl ?: return
        val delayMs = reconnectPolicy.nextDelayMs()
        if (delayMs == null) {
            _state.value = StreamState.Error("Unable to reconnect: $reason")
            return
        }

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            _state.value = StreamState.Reconnecting(
                attempt = reconnectPolicy.currentAttempt,
                nextDelayMs = delayMs,
                reason = reason
            )
            delay(delayMs)
            if (!released && currentUrl == url) {
                startPlayback(url, currentForceTcp, _isMuted.value)
            }
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 500,
                /* maxBufferMs = */ 1_000,
                /* bufferForPlaybackMs = */ 300,
                /* bufferForPlaybackAfterRebufferMs = */ 500
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        return ExoPlayer.Builder(appContext)
            .setLoadControl(loadControl)
            .build()
            .apply {
                addListener(playerListener)
                attachedView?.player = this
                player = this
            }
    }

    override fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        player?.volume = if (muted) 0f else 1f
    }

    override fun stop() {
        reconnectJob?.cancel()
        currentUrl = null
        authProxy?.stop()
        authProxy = null
        player?.stop()
        player?.clearMediaItems()
        _state.value = StreamState.Idle
    }

    override fun release() {
        if (released) return
        released = true
        reconnectJob?.cancel()
        currentUrl = null
        authProxy?.stop()
        authProxy = null
        attachedView?.player = null
        attachedView = null
        player?.removeListener(playerListener)
        player?.release()
        player = null
        scope.cancel()
        _state.value = StreamState.Idle
    }

    private fun isHevcDecoderFailure(error: PlaybackException): Boolean {
        var cause: Throwable? = error.cause
        while (cause != null) {
            if (cause is MediaCodecRenderer.DecoderInitializationException) {
                val mime = cause.mimeType.orEmpty()
                if (mime.contains("hevc", ignoreCase = true) || mime.contains("h265", ignoreCase = true)) {
                    return true
                }
            }
            cause = cause.cause
        }
        return false
    }

    companion object {
        private const val TAG = "ExoStreamPlayer"
    }
}

class ExoStreamPlayerFactory(
    private val appContext: Context
) : StreamPlayerFactory {
    override fun create(): StreamPlayer = ExoStreamPlayer(appContext)
}
