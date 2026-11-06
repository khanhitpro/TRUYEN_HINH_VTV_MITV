package com.xiaomi.vtvmitv

import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun IPTVVideoPlayer(
    channels: List<Channel>,
    currentChannelIndex: Int,
    currentStreamIndex: Int,
    onFallbackStream: (Int) -> Unit,
    onChannelChanged: (Channel, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    var retryCount by remember { mutableIntStateOf(0) }

    val currentChannel = channels.getOrNull(currentChannelIndex)

    val (exoPlayer, httpDataSourceFactory, trackSelector) = remember {
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Android TV; SMART-TV; Linux) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .setConnectTimeoutMs(8000)
            .setReadTimeoutMs(8000)
            .setAllowCrossProtocolRedirects(true)
            .setKeepPostFor302Redirects(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(6000, 30000, 800, 3000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(10000, true)
            .build()

        val renderersFactory = DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            setEnableDecoderFallback(true)
        }

        val selector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setForceHighestSupportedBitrate(true)
                    .setMinVideoSize(1280, 720)
                    .setMaxVideoSize(3840, 2160)
                    .setViewportSizeToPhysicalDisplaySize(context, true)
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowVideoNonSeamlessAdaptiveness(true)
            )
        }

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setTrackSelector(selector)
            .build().apply {
                playWhenReady = true
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
            }

        IPTVPlayerController.activePlayer = player
        Triple(player, dataSourceFactory, selector)
    }

    fun playCurrentStream() {
        if (channels.isEmpty()) return
        val channel = channels.getOrNull(currentChannelIndex) ?: return
        if (channel.streamUrls.isEmpty()) return

        val safeIdx = currentStreamIndex.coerceIn(0, channel.streamUrls.size - 1)
        val streamUrl = channel.streamUrls.getOrNull(safeIdx) ?: return

        try {
            val mediaItem = MediaItem.Builder()
                .setUri(streamUrl)
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .setLiveConfiguration(
                    MediaItem.LiveConfiguration.Builder()
                        .setTargetOffsetMs(5000)
                        .setMinOffsetMs(2000)
                        .setMaxOffsetMs(15000)
                        .setMinPlaybackSpeed(0.97f)
                        .setMaxPlaybackSpeed(1.03f)
                        .build()
                )
                .build()

            val mediaSource = HlsMediaSource.Factory(httpDataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)

            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true

            onChannelChanged(channel, currentChannelIndex)
        } catch (_: Throwable) {}
    }

    // Tự động phát khi đổi kênh hoặc đổi luồng
    DisposableEffect(currentChannelIndex, currentStreamIndex) {
        playCurrentStream()

        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val streams = currentChannel?.streamUrls ?: return
                if (retryCount < 2) {
                    retryCount++
                    coroutineScope.launch {
                        delay(1200)
                        playCurrentStream()
                    }
                    return
                }

                val nextIndex = currentStreamIndex + 1
                if (nextIndex < streams.size) {
                    retryCount = 0
                    val fallbackName = if (nextIndex == 1) "Dự phòng 1" else "Dự phòng 2"
                    Toast.makeText(context, "Đang kết nối lại $fallbackName...", Toast.LENGTH_SHORT).show()
                    onFallbackStream(nextIndex)
                } else {
                    coroutineScope.launch {
                        delay(2000)
                        retryCount = 0
                        onFallbackStream(0)
                        playCurrentStream()
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    retryCount = 0
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    // Tự động ép Track phân giải cao nhất
    DisposableEffect(exoPlayer) {
        val tracksListener = object : Player.Listener {
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                for (trackGroup in tracks.groups) {
                    if (trackGroup.type == C.TRACK_TYPE_VIDEO) {
                        var bestTrackIndex = -1
                        var maxBitrate = -1
                        var maxHeight = -1

                        for (i in 0 until trackGroup.length) {
                            val format = trackGroup.getTrackFormat(i)
                            if (trackGroup.isTrackSupported(i)) {
                                if (format.height > maxHeight || (format.height == maxHeight && format.bitrate > maxBitrate)) {
                                    maxHeight = format.height
                                    maxBitrate = format.bitrate
                                    bestTrackIndex = i
                                }
                            }
                        }

                        if (bestTrackIndex != -1) {
                            try {
                                val override = TrackSelectionOverride(trackGroup.mediaTrackGroup, bestTrackIndex)
                                trackSelector.setParameters(
                                    trackSelector.buildUponParameters()
                                        .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                        .addOverride(override)
                                )
                            } catch (_: Throwable) {}
                        }
                    }
                }
            }
        }
        exoPlayer.addListener(tracksListener)
        onDispose { exoPlayer.removeListener(tracksListener) }
    }

    // Quản lý vòng đời Activity (Pause/Resume/Destroy)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    exoPlayer.playWhenReady = false
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (exoPlayer.playbackState == Player.STATE_IDLE) {
                        playCurrentStream()
                    } else {
                        exoPlayer.playWhenReady = true
                    }
                }
                Lifecycle.Event.ON_DESTROY -> {
                    IPTVPlayerController.stopAndRelease()
                    exoPlayer.release()
                    IPTVPlayerController.activePlayer = null
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            IPTVPlayerController.stopAndRelease()
            exoPlayer.release()
            IPTVPlayerController.activePlayer = null
        }
    }

    // Render SurfaceView
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = false
                isFocusable = false
                isFocusableInTouchMode = false
                keepScreenOn = true
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        update = { playerView ->
            if (playerView.player != exoPlayer) {
                playerView.player = exoPlayer
            }
        },
        modifier = modifier.fillMaxSize()
    )
}