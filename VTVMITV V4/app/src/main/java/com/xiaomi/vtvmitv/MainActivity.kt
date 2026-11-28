package com.xiaomi.vtvmitv

import android.app.SearchManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

@OptIn(UnstableApi::class)
class MainActivity : ComponentActivity() {

    companion object {
        const val TAG = "MainActivity"
        const val PREFS_NAME = "vtvmitv_playlist_pref"
        const val KEY_CACHED_M3U = "cached_m3u_content"

        const val ACTION_STOP_PLAYER = "com.voicevtv.mitv.ACTION_STOP_PLAYER"
        const val ACTION_VOICE_SWITCH = "com.voicevtv.mitv.ACTION_VOICE_SWITCH"

        const val DEFAULT_M3U_URL =
            "https://raw.githubusercontent.com/khanhitpro/storetv/refs/heads/main/tv.m3u"

        const val DEFAULT_M3U_BACKUP = """
#EXTM3U
#EXTINF:-1,VTV1
https://vtv1.mediacdn.vn/vtv1hi/playlist.m3u8
#EXTINF:-1,VTV2
https://vtv2.mediacdn.vn/vtv2hi/playlist.m3u8
#EXTINF:-1,VTV3
https://vtv3.mediacdn.vn/vtv3hi/playlist.m3u8
#EXTINF:-1,VTV4
https://vtv4.mediacdn.vn/vtv4hi/playlist.m3u8
#EXTINF:-1,VTV5
https://vtv5.mediacdn.vn/vtv5hi/playlist.m3u8
#EXTINF:-1,VTV6
https://vtv6.mediacdn.vn/vtv6hi/playlist.m3u8
#EXTINF:-1,VTV7
https://vtv7.mediacdn.vn/vtv7hi/playlist.m3u8
#EXTINF:-1,VTV8
https://vtv8.mediacdn.vn/vtv8hi/playlist.m3u8
#EXTINF:-1,VTV9
https://vtv9.mediacdn.vn/vtv9hi/playlist.m3u8
"""

        @Volatile
        var isForeground = false

        @Volatile
        var activeInstance: MainActivity? = null

        fun switchChannelFromVoice(targetIndex: Int): Boolean {
            val activity = activeInstance ?: return false
            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    activity.performDirectSwitch(targetIndex)
                }
            }
            return true
        }
    }

    private var pendingTargetIndex: Int? = null
    private var pendingTargetChannelName: String? = null
    private var currentActiveIndex by mutableIntStateOf(0)
    private var isGridOverlayVisible by mutableStateOf(false)
    private var isPermissionPanelVisible by mutableStateOf(false)
    private var channelsState = mutableStateOf<List<Channel>>(emptyList())
    private var isLoadingState = mutableStateOf(true)
    private var isReceiversRegistered = false

    private val voiceCommandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_VOICE_SWITCH) {
                val index = intent.getIntExtra("target_index", -1)
                if (index >= 0) {
                    performDirectSwitch(index)
                }
            }
        }
    }

    private val stopPlayerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_STOP_PLAYER) {
                IPTVPlayerController.stopAndRelease()
                channelsState.value = emptyList()
                moveTaskToBack(true)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activeInstance = this

        setupBackHandler()
        handleIncomingIntent(intent)
        val initialChannels = loadInitialPlaylist()

        val targetIdx = pendingTargetIndex
        if (targetIdx != null && initialChannels.isNotEmpty() && targetIdx in initialChannels.indices) {
            currentActiveIndex = targetIdx
        }

        setContent {
            val channels by channelsState
            val isLoading by isLoadingState
            val activeIdx = currentActiveIndex
            val showOverlay = isGridOverlayVisible
            val showPermissionPanel = isPermissionPanelVisible

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading && channels.isEmpty() -> {
                        CircularProgressIndicator(color = Color(0xFF00E676))
                    }
                    channels.isNotEmpty() -> {
                        IPTVAppScreen(
                            channels = channels,
                            initialIndex = activeIdx,
                            onChannelChanged = { channel, index ->
                                currentActiveIndex = index
                                try {
                                    LauncherChannelBridge.updateWatchNextAsync(
                                        this@MainActivity,
                                        channel,
                                        index
                                    )
                                } catch (e: Throwable) {
                                    Log.w(TAG, "WatchNext error: ${e.message}")
                                }
                            }
                        )

                        if (showOverlay) {
                            ChannelGridGuideOverlay(
                                channels = channels,
                                currentIndex = activeIdx,
                                showPermissionPanel = showPermissionPanel,
                                onOpenPermissionPanel = { isPermissionPanelVisible = true },
                                onClosePermissionPanel = { isPermissionPanelVisible = false },
                                onSelectChannel = { selectedIdx ->
                                    isPermissionPanelVisible = false
                                    isGridOverlayVisible = false
                                    performDirectSwitch(selectedIdx)
                                },
                                onDismiss = {
                                    isPermissionPanelVisible = false
                                    isGridOverlayVisible = false
                                }
                            )
                        }
                    }
                }
            }
        }

        syncPlaylistBackground()
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    isPermissionPanelVisible -> isPermissionPanelVisible = false
                    isGridOverlayVisible -> isGridOverlayVisible = false
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val channels = channelsState.value
        if (channels.isEmpty()) return super.onKeyDown(keyCode, event)

        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (!isGridOverlayVisible) {
                    isGridOverlayVisible = true
                    true
                } else {
                    super.onKeyDown(keyCode, event)
                }
            }

            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (isGridOverlayVisible && !isPermissionPanelVisible) {
                    isPermissionPanelVisible = true
                    true
                } else {
                    super.onKeyDown(keyCode, event)
                }
            }

            KeyEvent.KEYCODE_DPAD_UP -> {
                if (!isGridOverlayVisible) {
                    val prev = if (currentActiveIndex - 1 < 0) channels.lastIndex else currentActiveIndex - 1
                    performDirectSwitch(prev)
                    true
                } else {
                    super.onKeyDown(keyCode, event)
                }
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (!isGridOverlayVisible) {
                    val next = (currentActiveIndex + 1) % channels.size
                    performDirectSwitch(next)
                    true
                } else {
                    super.onKeyDown(keyCode, event)
                }
            }

            KeyEvent.KEYCODE_BACK -> {
                when {
                    isPermissionPanelVisible -> {
                        isPermissionPanelVisible = false
                        true
                    }
                    isGridOverlayVisible -> {
                        isGridOverlayVisible = false
                        true
                    }
                    else -> super.onKeyDown(keyCode, event)
                }
            }

            else -> super.onKeyDown(keyCode, event)
        }
    }

    fun performDirectSwitch(targetIndex: Int) {
        val channels = channelsState.value
        if (channels.isNotEmpty() && targetIndex in channels.indices) {
            currentActiveIndex = targetIndex
            IPTVPlayerController.switchChannelDirectly(targetIndex)
            try {
                LauncherChannelBridge.updateWatchNextAsync(this, channels[targetIndex], targetIndex)
            } catch (e: Throwable) {
                Log.w(TAG, "WatchNext switch error: ${e.message}")
            }
        }
    }

    private fun loadInitialPlaylist(): List<Channel> {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val localCachedM3u = prefs.getString(KEY_CACHED_M3U, null) ?: DEFAULT_M3U_BACKUP

        return try {
            val quickChannels = M3UParser.parse(localCachedM3u)
            if (quickChannels.isNotEmpty()) {
                channelsState.value = quickChannels
                isLoadingState.value = false
                applyPendingChannel(quickChannels, clearWhenMatched = false)
            }
            quickChannels
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to load initial playlist: ${e.message}")
            isLoadingState.value = false
            emptyList()
        }
    }

    override fun onStart() {
        super.onStart()
        activeInstance = this
        registerAppReceivers()
    }

    private fun registerAppReceivers() {
        if (isReceiversRegistered) return
        val stopFilter = IntentFilter(ACTION_STOP_PLAYER)
        val voiceFilter = IntentFilter(ACTION_VOICE_SWITCH)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stopPlayerReceiver, stopFilter, Context.RECEIVER_EXPORTED)
            registerReceiver(voiceCommandReceiver, voiceFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(stopPlayerReceiver, stopFilter)
            registerReceiver(voiceCommandReceiver, voiceFilter)
        }
        isReceiversRegistered = true
    }

    private fun unregisterAppReceivers() {
        if (!isReceiversRegistered) return
        try {
            unregisterReceiver(stopPlayerReceiver)
            unregisterReceiver(voiceCommandReceiver)
        } catch (e: Throwable) {
            Log.w(TAG, "Unregister receiver warning: ${e.message}")
        } finally {
            isReceiversRegistered = false
        }
    }

    override fun onResume() {
        super.onResume()
        activeInstance = this
        isForeground = true
        if (channelsState.value.isEmpty()) {
            loadInitialPlaylist()
        }
    }

    override fun onPause() {
        super.onPause()
        isForeground = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        activeInstance = this
        handleIncomingIntent(intent)

        var channels = channelsState.value
        if (channels.isEmpty()) {
            channels = loadInitialPlaylist()
        }

        lifecycleScope.launch(Dispatchers.Main) {
            delay(120)
            val currentChannels = channelsState.value.ifEmpty { channels }
            if (currentChannels.isNotEmpty()) {
                applyPendingChannel(currentChannels, clearWhenMatched = true)
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val data: Uri? = intent.data
        if (data != null && data.scheme == "vtvmitv") {
            val indexParam = data.getQueryParameter("index")
            if (!indexParam.isNullOrBlank()) {
                val idx = indexParam.toIntOrNull()
                if (idx != null && idx >= 0) {
                    pendingTargetIndex = idx
                    pendingTargetChannelName = null
                    return
                }
            }

            val name = data.getQueryParameter("name")
            if (!name.isNullOrBlank()) {
                pendingTargetChannelName = name
                pendingTargetIndex = null
                return
            }

            val url = data.getQueryParameter("url")
            if (!url.isNullOrBlank()) {
                val matched = channelsState.value.indexOfFirst { it.streamUrls.contains(url) }
                if (matched != -1) {
                    pendingTargetIndex = matched
                    pendingTargetChannelName = null
                    return
                }
            }

            val pathSegment = data.lastPathSegment
            if (!pathSegment.isNullOrBlank() && pathSegment != "play") {
                pendingTargetChannelName = pathSegment
                pendingTargetIndex = null
                return
            }
        }

        if (pendingTargetIndex == null) {
            val query = intent.getStringExtra(SearchManager.QUERY)
                ?: intent.getStringExtra(MediaStore.EXTRA_MEDIA_TITLE)
                ?: intent.getStringExtra("android.speech.extra.QUERY")
                ?: intent.getStringExtra(SearchManager.EXTRA_DATA_KEY)
                ?: intent.getStringExtra("query")

            if (!query.isNullOrBlank()) {
                pendingTargetChannelName = query
                pendingTargetIndex = null
            }
        }
    }

    private fun applyPendingChannel(channels: List<Channel>, clearWhenMatched: Boolean = true) {
        if (channels.isEmpty()) return

        val targetIdx = pendingTargetIndex
        if (targetIdx != null) {
            if (targetIdx in channels.indices) {
                performDirectSwitch(targetIdx)
                if (clearWhenMatched) {
                    pendingTargetIndex = null
                    pendingTargetChannelName = null
                }
            }
            return
        }

        val rawTarget = pendingTargetChannelName ?: return
        val trimmed = rawTarget.trim()
        val lower = trimmed.lowercase()

        val extractedNumber = VoiceMatcher.extractChannelNumber(trimmed)
        if (extractedNumber != null) {
            val calcIndex = extractedNumber - 1
            if (calcIndex in channels.indices) {
                performDirectSwitch(calcIndex)
                if (clearWhenMatched) pendingTargetChannelName = null
                return
            }
        }

        val isExplicitYouTube = lower.contains("youtube") ||
                lower.contains("du tu") ||
                lower.contains("dù tu") ||
                lower.contains("du túp")

        if (isExplicitYouTube) {
            YouTubeLauncher.open(this, trimmed)
            if (clearWhenMatched) pendingTargetChannelName = null
            return
        }

        val matchedIndex = VoiceMatcher.matchChannelName(trimmed, channels)
        if (matchedIndex != -1) {
            performDirectSwitch(matchedIndex)
            if (clearWhenMatched) pendingTargetChannelName = null
            return
        }

        YouTubeLauncher.open(this, trimmed)
        if (clearWhenMatched) pendingTargetChannelName = null
    }

    private fun syncPlaylistBackground() {
        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val networkM3u = fetchM3uFromNetwork(DEFAULT_M3U_URL)

            if (!networkM3u.isNullOrBlank()) {
                val newChannels = try {
                    M3UParser.parse(networkM3u)
                } catch (e: Throwable) {
                    Log.w(TAG, "Failed to parse network M3U: ${e.message}")
                    emptyList()
                }

                if (newChannels.isNotEmpty()) {
                    prefs.edit().putString(KEY_CACHED_M3U, networkM3u).apply()

                    withContext(Dispatchers.Main) {
                        val sizeChanged = channelsState.value.size != newChannels.size
                        if (channelsState.value.isEmpty() || sizeChanged) {
                            channelsState.value = newChannels
                            isLoadingState.value = false
                            applyPendingChannel(newChannels, clearWhenMatched = true)
                        }
                    }

                    try {
                        LauncherChannelBridge.syncChannelsAsync(this@MainActivity, newChannels)
                    } catch (e: Throwable) {
                        Log.w(TAG, "Launcher sync error: ${e.message}")
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    if (channelsState.value.isEmpty()) {
                        isLoadingState.value = false
                    }
                }
            }
        }
    }

    private fun fetchM3uFromNetwork(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Android TV; SMART-TV; Linux) AppleWebKit/537.36"
                )
                instanceFollowRedirects = true
                connect()
            }

            if (connection.responseCode in 200..299) {
                BufferedReader(
                    InputStreamReader(connection.inputStream, StandardCharsets.UTF_8)
                ).use { reader ->
                    val sb = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        sb.append(line).append('\n')
                    }
                    sb.toString()
                }
            } else {
                Log.w(TAG, "HTTP status ${connection.responseCode} when fetching M3U")
                null
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Network M3U error: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    override fun onStop() {
        super.onStop()
        unregisterAppReceivers()
        if (isFinishing) {
            isForeground = false
            if (activeInstance == this) {
                activeInstance = null
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterAppReceivers()
        isForeground = false
        if (activeInstance == this) {
            activeInstance = null
        }
    }
}