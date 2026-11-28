package com.xiaomi.vtvmitv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class IndexedChannel(
    val originalIndex: Int,
    val channel: Channel,
    val group: String
)

private fun inferGroup(channel: Channel): String {
    val nameUpper = channel.name.trim().uppercase()
    return when {
        nameUpper.startsWith("VTV") -> "VTV"
        nameUpper.startsWith("HTV") -> "HTV"
        nameUpper.contains("VTC") || nameUpper.contains("SCTV") || nameUpper.contains("THVL") -> "Truyền hình"
        else -> "Kênh khác"
    }
}

@Composable
fun ChannelGridGuideOverlay(
    channels: List<Channel>,
    currentIndex: Int,
    showPermissionPanel: Boolean = false,
    onOpenPermissionPanel: () -> Unit = {},
    onClosePermissionPanel: () -> Unit = {},
    onSelectChannel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    if (showPermissionPanel) {
        AppPermissionPanel(
            onBack = onClosePermissionPanel
        )
        return
    }

    val indexedChannels = remember(channels) {
        channels.mapIndexed { idx, ch ->
            IndexedChannel(
                originalIndex = idx,
                channel = ch,
                group = inferGroup(ch)
            )
        }
    }

    val groups = remember(indexedChannels) {
        listOf("Tất cả") + indexedChannels.map { it.group }.distinct()
    }

    var selectedGroup by remember { mutableStateOf("Tất cả") }
    var voicePermStatus by remember {
        mutableStateOf("Sẵn sàng cấp quyền Voice Kanisss Google & ADB")
    }
    var btnVoiceFocused by remember { mutableStateOf(false) }
    var btnPermFocused by remember { mutableStateOf(false) }

    val filteredGridItems = remember(indexedChannels, selectedGroup) {
        if (selectedGroup == "Tất cả") {
            indexedChannels
        } else {
            indexedChannels.filter { it.group == selectedGroup }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE60B0E14))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // BÊN TRÁI: Giữ nguyên danh sách kênh theo thứ tự gốc
            Column(
                modifier = Modifier
                    .weight(0.28f)
                    .fillMaxHeight()
                    .background(Color(0xFF141923), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "DANH SÁCH KÊNH",
                    color = Color(0xFF00E676),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(indexedChannels, key = { it.originalIndex }) { item ->
                        val isCurrent = item.originalIndex == currentIndex
                        var focused by remember { mutableStateOf(false) }

                        Surface(
                            color = when {
                                focused -> Color(0xFF1F3B2D)
                                isCurrent -> Color(0xFF1D293B)
                                else -> Color.Transparent
                            },
                            border = if (focused) BorderStroke(1.5.dp, Color(0xFF00E676)) else null,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.isFocused }
                                .focusable()
                                .clickable { onSelectChannel(item.originalIndex) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.originalIndex + 1}.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 13.sp,
                                    modifier = Modifier.width(28.dp)
                                )
                                Text(
                                    text = item.channel.name,
                                    color = if (isCurrent || focused) Color.White else Color(0xFFE2E8F0),
                                    fontWeight = if (isCurrent || focused) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // BÊN PHẢI: Phân nhóm + Lưới kênh + Hướng dẫn ADB / Quyền App & Voice
            Column(
                modifier = Modifier
                    .weight(0.72f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Thanh phân nhóm kênh
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF141923), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "PHÂN NHÓM KÊNH (${filteredGridItems.size})",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(groups) { group ->
                            val active = group == selectedGroup
                            var focused by remember { mutableStateOf(false) }

                            Surface(
                                color = when {
                                    active -> Color(0xFF0284C7)
                                    focused -> Color(0xFF1E293B)
                                    else -> Color(0xFF1E2430)
                                },
                                border = if (focused) BorderStroke(1.5.dp, Color(0xFF00E676)) else null,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .onFocusChanged { focused = it.isFocused }
                                    .focusable()
                                    .clickable { selectedGroup = group }
                            ) {
                                Text(
                                    text = group,
                                    color = Color.White,
                                    fontWeight = if (active || focused) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Lưới kênh dạng Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxWidth()
                        .background(Color(0xFF141923), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    items(filteredGridItems, key = { it.originalIndex }) { item ->
                        val isCurrent = item.originalIndex == currentIndex
                        var focused by remember { mutableStateOf(false) }

                        Surface(
                            color = when {
                                focused -> Color(0xFF1F3B2D)
                                isCurrent -> Color(0xFF1E293B)
                                else -> Color(0xFF1B2230)
                            },
                            border = BorderStroke(
                                width = if (focused) 2.dp else 1.dp,
                                color = when {
                                    focused -> Color(0xFF00E676)
                                    isCurrent -> Color(0xFF38BDF8)
                                    else -> Color(0xFF2A3446)
                                }
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .onFocusChanged { focused = it.isFocused }
                                .focusable()
                                .clickable { onSelectChannel(item.originalIndex) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Kênh ${item.originalIndex + 1} • ${item.group}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.channel.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Khung hướng dẫn bên phải: Điều khiển + Quyền App/Voice + Lệnh ADB + Nút Voice Kanisss Google
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxWidth()
                        .background(Color(0xFF141923), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HƯỚNG DẪN & CẤP QUYỀN ADB / VOICE",
                            color = Color(0xFFFACC15),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (btnPermFocused) Color(0xFF1D4ED8) else Color(0xFF273244),
                                border = BorderStroke(
                                    width = if (btnPermFocused) 2.dp else 1.dp,
                                    color = if (btnPermFocused) Color(0xFF38BDF8) else Color(0xFF475569)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .onFocusChanged { btnPermFocused = it.isFocused }
                                    .focusable()
                                    .clickable { onOpenPermissionPanel() }
                            ) {
                                Text(
                                    text = "Cấp quyền App (▶)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                color = if (btnVoiceFocused) Color(0xFF059669) else Color(0xFF0284C7),
                                border = BorderStroke(
                                    width = if (btnVoiceFocused) 2.dp else 1.dp,
                                    color = if (btnVoiceFocused) Color(0xFF00E676) else Color(0xFF7DD3FC)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .onFocusChanged { btnVoiceFocused = it.isFocused }
                                    .focusable()
                                    .clickable {
                                        AdbPermissionHelper.grantVoiceKanisssGoogle(context) { status ->
                                            voicePermStatus = status
                                        }
                                    }
                            ) {
                                Text(
                                    text = "Cấp quyền Voice Kanisss Google",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = voicePermStatus,
                        color = Color(0xFF34D399),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "• Lên / Xuống (ngoài bảng): Chuyển kênh nhanh theo danh sách gốc; Phím OK/Enter mở lưới phân nhóm; Bấm Sang Phải (▶) mở Cấp quyền; Back để đóng.",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Quyền cần thiết cho App: Truy cập mạng/M3U, hiển thị đè (SYSTEM_ALERT_WINDOW), bộ nhớ/cache.",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Quyền cần thiết cho App chạy Voice: Quyền Micro (RECORD_AUDIO), WRITE_SECURE_SETTINGS, đăng ký Voice/Assistant Service.",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "• Cấp quyền qua ADB:",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )

                    AdbPermissionHelper.requiredAdbCommands.forEach { cmd ->
                        Text(
                            text = "  $cmd",
                            color = Color(0xFFCBD5E1),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}