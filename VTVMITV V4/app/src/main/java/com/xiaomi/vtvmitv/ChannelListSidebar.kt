package com.xiaomi.vtvmitv

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun ChannelListSidebar(
    visible: Boolean,
    channels: List<Channel>,
    currentChannelIndex: Int,
    listState: LazyListState,
    listFocusRequester: FocusRequester,
    onSelectChannel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    val targetApkUrl = "https://khoappxiaomi.storetv.workers.dev/apk/mitv_update.apk"

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it },
        exit = fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it },
        modifier = modifier
            .fillMaxHeight()
            .width(360.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF0C0909).copy(alpha = 0.95f),
                            Color(0xFF100B0B).copy(alpha = 0.90f),
                            Color(0xFF140D0D).copy(alpha = 0.80f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE50914).copy(alpha = 0.7f),
                            Color(0xFFE50914).copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
                )
                .padding(start = 20.dp, end = 16.dp, top = 28.dp, bottom = 20.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFE50914))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TRUYỀN HÌNH VTV MITV",
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${channels.size} Kênh phát sóng trực tiếp",
                            color = Color(0xFFA59090),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    val downloadInteraction = remember { MutableInteractionSource() }
                    val isDownloadFocused by downloadInteraction.collectIsFocusedAsState()

                    fun triggerDownload() {
                        if (!isDownloading) {
                            isDownloading = true
                            downloadProgress = 0
                            Toast.makeText(context, "Đang tải bản cập nhật...", Toast.LENGTH_SHORT).show()
                            coroutineScope.launch {
                                ApkDownloader.downloadAndInstall(
                                    context = context,
                                    apkUrl = targetApkUrl,
                                    onProgress = { progress -> downloadProgress = progress },
                                    onError = { err ->
                                        isDownloading = false
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                                isDownloading = false
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isDownloadFocused) Color(0xFFE50914)
                                else Color(0xFF2B1416)
                            )
                            .border(
                                width = if (isDownloadFocused) 1.8.dp else 1.dp,
                                color = if (isDownloadFocused) Color.White else Color(0xFFE50914).copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .focusable(interactionSource = downloadInteraction)
                            .clickable(interactionSource = downloadInteraction, indication = null) {
                                triggerDownload()
                            }
                            .onKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown &&
                                    (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                                            keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER ||
                                            keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
                                ) {
                                    triggerDownload()
                                    true
                                } else false
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDownloading) "$downloadProgress%" else "⬇ UPDATE",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = channels,
                        key = { index, item -> "${index}_${item.name}" }
                    ) { index, channel ->
                        val isPlaying = index == currentChannelIndex
                        val logoResId = LauncherChannelBridge.getLocalLogoResId(context, channel.name)

                        CommercialChannelCard(
                            index = index,
                            channel = channel,
                            logoResId = logoResId,
                            isPlaying = isPlaying,
                            itemFocusRequester = if (isPlaying || (currentChannelIndex !in channels.indices && index == 0)) listFocusRequester else null,
                            onSelect = { onSelectChannel(index) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommercialChannelCard(
    index: Int,
    channel: Channel,
    logoResId: Int,
    isPlaying: Boolean,
    itemFocusRequester: FocusRequester? = null,
    onSelect: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 150),
        label = "CardScale"
    )

    val cardBackgroundModifier = when {
        isFocused -> Modifier.background(
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF00E676),
                    Color(0xFF00C853)
                )
            )
        )
        isPlaying -> Modifier.background(
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFE50914).copy(alpha = 0.25f),
                    Color(0xFF2B1214).copy(alpha = 0.40f)
                )
            )
        )
        else -> Modifier.background(Color(0xFF1A1314).copy(alpha = 0.55f))
    }

    val cardBorderModifier = when {
        isFocused -> Modifier.border(2.dp, Color.White, RoundedCornerShape(12.dp))
        isPlaying -> Modifier.border(1.2.dp, Color(0xFFE50914).copy(alpha = 0.75f), RoundedCornerShape(12.dp))
        else -> Modifier.border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
    }

    var itemModifier = Modifier
        .fillMaxWidth()
        .scale(scale)
        .clip(RoundedCornerShape(12.dp))
        .then(cardBackgroundModifier)
        .then(cardBorderModifier)

    if (itemFocusRequester != null) {
        itemModifier = itemModifier.focusRequester(itemFocusRequester)
    }

    Box(
        modifier = itemModifier
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) { onSelect() }
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown &&
                    (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                            keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER ||
                            keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
                ) {
                    onSelect()
                    true
                } else false
            }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = String.format("%02d", index + 1),
                    color = when {
                        isFocused -> Color.Black.copy(alpha = 0.85f)
                        isPlaying -> Color(0xFFFF5252)
                        else -> Color(0xFF7A6B6D)
                    },
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(26.dp)
                )

                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .border(1.dp, Color.Black.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = if (logoResId != 0) logoResId else R.drawable.ic_app_mitv),
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = channel.name,
                    color = if (isFocused) Color.Black else Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = if (isFocused || isPlaying) FontWeight.Black else FontWeight.SemiBold,
                    maxLines = 1,
                    style = TextStyle(
                        shadow = if (isFocused) null else Shadow(
                            color = Color.Black.copy(alpha = 0.90f),
                            offset = Offset(1.5f, 1.5f),
                            blurRadius = 2.5f
                        )
                    )
                )
            }

            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isFocused) Color.Black.copy(alpha = 0.25f) else Color(0xFFE50914))
                        .padding(horizontal = 6.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = "LIVE",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}