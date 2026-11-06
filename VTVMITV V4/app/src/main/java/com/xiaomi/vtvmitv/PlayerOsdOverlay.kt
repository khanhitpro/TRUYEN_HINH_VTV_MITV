package com.xiaomi.vtvmitv

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlayerOsdOverlay(
    visible: Boolean,
    channelIndex: Int,
    channel: Channel?,
    streamIndex: Int,
    networkState: NetworkInfoState,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
            .fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.70f),
                            Color.Black.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(horizontal = 38.dp, vertical = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RealtimeClockBadge()

                    Spacer(modifier = Modifier.width(18.dp))

                    Column {
                        Text(
                            text = "${channelIndex + 1}. ${channel?.name ?: "VTV"}",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.95f),
                                    offset = Offset(2f, 2f),
                                    blurRadius = 3f
                                )
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Phát trực tiếp chuẩn truyền hình số vệ tinh • Tỷ lệ 16:9",
                            color = Color(0xFFD6D6D6),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black,
                                    offset = Offset(1.5f, 1.5f),
                                    blurRadius = 2f
                                )
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF141414), RoundedCornerShape(6.dp))
                            .border(1.2.dp, Color(0xFF333333), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (networkState.isGoodQuality) Color(0xFF00E676) else Color(0xFFFF5252))
                            )

                            Spacer(modifier = Modifier.width(7.dp))

                            Text(
                                text = "${networkState.connectionType} • ${networkState.speedText}",
                                color = if (networkState.isGoodQuality) Color.White else Color(0xFFFFD600),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                style = TextStyle(
                                    shadow = Shadow(color = Color.Black, offset = Offset(1f, 1f), blurRadius = 2f)
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .background(Color(0xFF141414), RoundedCornerShape(6.dp))
                            .border(1.2.dp, Color(0xFF444444), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        val streamText = when (streamIndex) {
                            0 -> "Luồng chính"
                            1 -> "Dự phòng 1"
                            else -> "Dự phòng 2"
                        }
                        Text(
                            text = streamText,
                            color = if (streamIndex == 0) Color(0xFF00E676) else Color(0xFFFFD600),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(
                                shadow = Shadow(color = Color.Black, offset = Offset(1f, 1f), blurRadius = 2f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .background(Color(0xFFE50914), RoundedCornerShape(6.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "1080p FHD",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            style = TextStyle(
                                shadow = Shadow(color = Color.Black, offset = Offset(1.5f, 1.5f), blurRadius = 2f)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RealtimeClockBadge() {
    var timeText by remember { mutableStateOf("00:00") }
    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            timeText = sdf.format(Date())
            delay(1000)
        }
    }

    Box(
        modifier = Modifier
            .background(Color(0xFF101010), RoundedCornerShape(6.dp))
            .border(1.2.dp, Color(0xFF4F4F4F), RoundedCornerShape(6.dp))
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = timeText,
            color = Color.White,
            fontSize = 17.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            style = TextStyle(
                shadow = Shadow(
                    color = Color.Black,
                    offset = Offset(1.5f, 1.5f),
                    blurRadius = 2.5f
                )
            )
        )
    }
}