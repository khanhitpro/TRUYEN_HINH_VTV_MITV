package com.xiaomi.vtvmitv

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AdbSidebarPanel(
    visible: Boolean,
    focusRequester: FocusRequester,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isAdbRunning by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it },
        exit = fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it },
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
                            Color(0xFF0D2015).copy(alpha = 0.85f),
                            Color(0xFF0A1810).copy(alpha = 0.92f),
                            Color(0xFF07120C).copy(alpha = 0.96f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF00E676).copy(alpha = 0.7f),
                            Color(0xFF00E676).copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                )
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF00E676))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "CẤU HÌNH GIỌNG NÓI ADB",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Dành riêng cho Xiaomi TV Android 10 nội địa. Cho phép app tự cấp quyền ghi âm & liên kết Google Katniss qua cổng mạng nội bộ 127.0.0.1:5555.",
                        color = Color(0xFFB0C4B8),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF132A1D), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF00E676).copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "YÊU CẦU TIỀN ĐỀ:",
                                color = Color(0xFF00E676),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "1. Bật Gỡ lỗi USB (USB Debugging)\n2. Bật Gỡ lỗi qua mạng (Port 5555)\n3. Tích 'Luôn cho phép' khi TV hỏi",
                                color = Color.White,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                val adbInteraction = remember { MutableInteractionSource() }
                val isAdbFocused by adbInteraction.collectIsFocusedAsState()

                fun triggerAdbFix() {
                    if (!isAdbRunning) {
                        isAdbRunning = true
                        Toast.makeText(context, "Đang kết nối ADB nội bộ 127.0.0.1...", Toast.LENGTH_SHORT).show()
                        coroutineScope.launch {
                            val ok = LocalAdbManager.autoGrantPermissions(context)
                            withContext(Dispatchers.Main) {
                                isAdbRunning = false
                                if (ok) {
                                    Toast.makeText(context, "✅ Kích hoạt quyền giọng nói thành công!", Toast.LENGTH_LONG).show()
                                    onDismiss()
                                } else {
                                    Toast.makeText(context, "⚠️ Cổng 5555 chưa mở. Hãy kiểm tra Cài đặt nhà phát triển!", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isAdbFocused) Color(0xFF00E676)
                            else Color(0xFF163825)
                        )
                        .border(
                            width = if (isAdbFocused) 2.dp else 1.dp,
                            color = if (isAdbFocused) Color.White else Color(0xFF00E676).copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .focusable(interactionSource = adbInteraction)
                        .clickable(interactionSource = adbInteraction, indication = null) {
                            triggerAdbFix()
                        }
                        .onKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown) {
                                when (keyEvent.nativeKeyEvent.keyCode) {
                                    KeyEvent.KEYCODE_DPAD_CENTER,
                                    KeyEvent.KEYCODE_ENTER,
                                    KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                        triggerAdbFix()
                                        true
                                    }
                                    // Bấm phím Trái hoặc Back khi đang ở nút này sẽ lập tức đóng bảng
                                    KeyEvent.KEYCODE_DPAD_LEFT,
                                    KeyEvent.KEYCODE_BACK -> {
                                        onDismiss()
                                        true
                                    }
                                    else -> false
                                }
                            } else false
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isAdbRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = if (isAdbFocused) Color.Black else Color.White,
                                strokeWidth = 2.dp
                            )
                        }
                        Text(
                            text = if (isAdbRunning) "Đang kích hoạt..." else "⚡ XIN QUYỀN GIỌNG NÓI",
                            color = if (isAdbFocused) Color.Black else Color(0xFF00E676),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}