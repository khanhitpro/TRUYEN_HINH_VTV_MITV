package com.xiaomi.vtvmitv

import android.view.KeyEvent
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@UnstableApi
object IPTVPlayerController {
    var activePlayer: ExoPlayer? = null
    var onSwitchChannel: ((Int) -> Unit)? = null

    fun stopAndRelease() {
        try {
            activePlayer?.apply {
                playWhenReady = false
                stop()
                clearMediaItems()
            }
        } catch (_: Throwable) {}
    }

    fun switchChannelDirectly(index: Int): Boolean {
        return onSwitchChannel?.let {
            it(index)
            true
        } ?: false
    }
}

@OptIn(UnstableApi::class)
@Composable
fun IPTVAppScreen(
    channels: List<Channel>,
    initialIndex: Int = 0,
    onChannelChanged: (Channel, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentChannelIndex by remember { mutableIntStateOf(initialIndex.coerceAtLeast(0)) }
    var currentStreamIndex by remember { mutableIntStateOf(0) }

    var showChannelList by remember { mutableStateOf(false) }
    var showAdbPanel by remember { mutableStateOf(false) }
    var showOsd by remember { mutableStateOf(true) }

    val networkState by produceState(initialValue = NetworkInfoState()) {
        NetworkSpeedMonitor.observeNetworkSpeed(context).collect { value = it }
    }

    val mainFocusRequester = remember { FocusRequester() }
    val listFocusRequester = remember { FocusRequester() }
    val adbFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    val currentChannel = channels.getOrNull(currentChannelIndex)
    val isAnyPanelOpen = showChannelList || showAdbPanel

    DisposableEffect(channels) {
        IPTVPlayerController.onSwitchChannel = { targetIdx ->
            if (channels.isNotEmpty() && targetIdx in channels.indices) {
                currentChannelIndex = targetIdx
                currentStreamIndex = 0
                showChannelList = false
                showAdbPanel = false
                showOsd = true
            }
        }
        onDispose {
            IPTVPlayerController.onSwitchChannel = null
        }
    }

    LaunchedEffect(currentChannelIndex, currentStreamIndex, showOsd) {
        if (showOsd) {
            delay(4000)
            showOsd = false
        }
    }

    LaunchedEffect(showChannelList) {
        if (showChannelList && channels.isNotEmpty()) {
            coroutineScope.launch {
                try {
                    listState.scrollToItem(currentChannelIndex.coerceAtLeast(0))
                    delay(60)
                    listFocusRequester.requestFocus()
                } catch (_: Throwable) {}
            }
        }
    }

    LaunchedEffect(showAdbPanel) {
        if (showAdbPanel) {
            coroutineScope.launch {
                delay(60)
                try { adbFocusRequester.requestFocus() } catch (_: Throwable) {}
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(mainFocusRequester)
            .focusable(!isAnyPanelOpen)
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                            if (!isAnyPanelOpen && channels.isNotEmpty()) {
                                currentChannelIndex = (currentChannelIndex + 1) % channels.size
                                currentStreamIndex = 0
                                showOsd = true
                                true
                            } else false
                        }

                        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
                            if (!isAnyPanelOpen && channels.isNotEmpty()) {
                                currentChannelIndex = if (currentChannelIndex - 1 < 0) channels.size - 1 else currentChannelIndex - 1
                                currentStreamIndex = 0
                                showOsd = true
                                true
                            } else false
                        }

                        // SANG TRÁI -> MỞ DANH SÁCH KÊNH
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!isAnyPanelOpen) {
                                showChannelList = true
                                showAdbPanel = false
                                true
                            } else false
                        }

                        // SANG PHẢI -> MỞ BẢNG XIN QUYỀN ADB
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!isAnyPanelOpen) {
                                showAdbPanel = true
                                showChannelList = false
                                true
                            } else false
                        }

                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (!isAnyPanelOpen) {
                                showOsd = true
                                Toast.makeText(context, "Đang tải lại...", Toast.LENGTH_SHORT).show()
                                true
                            } else false
                        }

                        KeyEvent.KEYCODE_BACK -> {
                            if (isAnyPanelOpen) {
                                showChannelList = false
                                showAdbPanel = false
                                coroutineScope.launch {
                                    delay(40)
                                    mainFocusRequester.requestFocus()
                                }
                                true
                            } else false
                        }

                        else -> false
                    }
                } else false
            }
    ) {
        // Trình phát Video độc lập
        IPTVVideoPlayer(
            channels = channels,
            currentChannelIndex = currentChannelIndex,
            currentStreamIndex = currentStreamIndex,
            onFallbackStream = { newIndex -> currentStreamIndex = newIndex },
            onChannelChanged = { channel, idx ->
                showOsd = true
                onChannelChanged(channel, idx)
            }
        )

        // Thanh OSD thông tin
        PlayerOsdOverlay(
            visible = showOsd && !isAnyPanelOpen,
            channelIndex = currentChannelIndex,
            channel = currentChannel,
            streamIndex = currentStreamIndex,
            networkState = networkState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // BẢNG DANH SÁCH KÊNH (BẤM SANG TRÁI -> TRƯỢT TỪ BÊN TRÁI RA)
        ChannelListSidebar(
            visible = showChannelList,
            channels = channels,
            currentChannelIndex = currentChannelIndex,
            listState = listState,
            listFocusRequester = listFocusRequester,
            onSelectChannel = { index ->
                currentChannelIndex = index
                currentStreamIndex = 0
                showChannelList = false
                coroutineScope.launch {
                    delay(40)
                    mainFocusRequester.requestFocus()
                }
            },
            modifier = Modifier.align(Alignment.CenterStart)
        )

        // BẢNG XIN QUYỀN ADB (BẤM SANG PHẢI -> TRƯỢT TỪ BÊN PHẢI RA)
        AdbSidebarPanel(
            visible = showAdbPanel,
            focusRequester = adbFocusRequester,
            onDismiss = {
                showAdbPanel = false
                coroutineScope.launch {
                    delay(40)
                    mainFocusRequester.requestFocus()
                }
            },
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }

    LaunchedEffect(Unit) {
        try { mainFocusRequester.requestFocus() } catch (_: Throwable) {}
    }
}