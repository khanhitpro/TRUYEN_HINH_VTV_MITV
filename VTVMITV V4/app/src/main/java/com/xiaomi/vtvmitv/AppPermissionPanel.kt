package com.xiaomi.vtvmitv

import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class AppPermItem(
    val key: String,
    val title: String,
    val adbGrantCmd: String,
    val adbRevokeCmd: String,
    val adbDefaultCmd: String? = null,
    val androidPermission: String? = null,
    val isAppOpsOnly: Boolean = false
)

@Composable
fun AppPermissionPanel(
    targetPackage: String = "com.voicevtv.mitv",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf("Quyền ứng dụng") }
    var statusBanner by remember {
        mutableStateOf("Bấm sang phải (▶) để mở • Chọn nút bằng OK trên Remote")
    }

    val allItems = remember(targetPackage) {
        listOf(
            AppPermItem(
                key = "REQUEST_INSTALL_PACKAGES",
                title = "REQUEST_INSTALL_PACKAGES",
                adbGrantCmd = "cmd appops set $targetPackage REQUEST_INSTALL_PACKAGES allow",
                adbRevokeCmd = "cmd appops set $targetPackage REQUEST_INSTALL_PACKAGES ignore",
                adbDefaultCmd = "cmd appops set $targetPackage REQUEST_INSTALL_PACKAGES default",
                isAppOpsOnly = true
            ),
            AppPermItem(
                key = "RECORD_AUDIO",
                title = "RECORD_AUDIO",
                adbGrantCmd = "pm grant $targetPackage android.permission.RECORD_AUDIO",
                adbRevokeCmd = "pm revoke $targetPackage android.permission.RECORD_AUDIO",
                androidPermission = "android.permission.RECORD_AUDIO"
            ),
            AppPermItem(
                key = "SYSTEM_ALERT_WINDOW",
                title = "SYSTEM_ALERT_WINDOW",
                adbGrantCmd = "cmd appops set $targetPackage SYSTEM_ALERT_WINDOW allow",
                adbRevokeCmd = "cmd appops set $targetPackage SYSTEM_ALERT_WINDOW ignore",
                adbDefaultCmd = "cmd appops set $targetPackage SYSTEM_ALERT_WINDOW default",
                isAppOpsOnly = true
            ),
            AppPermItem(
                key = "WRITE_SECURE_SETTINGS",
                title = "WRITE_SECURE_SETTINGS",
                adbGrantCmd = "pm grant $targetPackage android.permission.WRITE_SECURE_SETTINGS",
                adbRevokeCmd = "pm revoke $targetPackage android.permission.WRITE_SECURE_SETTINGS",
                androidPermission = "android.permission.WRITE_SECURE_SETTINGS"
            )
        )
    }

    val visibleItems = remember(allItems, selectedTab) {
        if (selectedTab == "AppOps") {
            allItems.filter { it.isAppOpsOnly || it.key == "RECORD_AUDIO" }
        } else {
            allItems
        }
    }

    val statesMap = remember {
        mutableStateMapOf<String, String>().apply {
            put("REQUEST_INSTALL_PACKAGES", "Cho phép")
            put("RECORD_AUDIO", "✓ Đã cấp")
            put("SYSTEM_ALERT_WINDOW", "Mặc định")
            put("WRITE_SECURE_SETTINGS", "Mặc định")
        }
    }

    fun refreshStates() {
        allItems.forEach { item ->
            val perm = item.androidPermission
            if (perm != null) {
                val granted = checkTargetPermissionSafe(context, targetPackage, perm)
                statesMap[item.key] = if (granted) "✓ Đã cấp" else "Mặc định"
            }
        }
        statusBanner = "Đã đọc lại trạng thái quyền cho $targetPackage"
    }

    LaunchedEffect(targetPackage) {
        refreshStates()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F5F8))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Thanh tiêu đề trên cùng
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeumoActionButton(
                    label = "< Quay lại",
                    accentColor = Color(0xFF334155),
                    onClick = onBack
                )

                Column {
                    Text(
                        text = "Truyền Hình VTV MITV",
                        color = Color(0xFF1E293B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = targetPackage,
                        color = Color(0xFF64748B),
                        fontSize = 12.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeumoActionButton(
                    label = "Cấp quyền Voice Kanisss Google",
                    accentColor = Color(0xFFB45309),
                    onClick = {
                        AdbPermissionHelper.grantVoiceKanisssGoogle(
                            context = context,
                            targetPackage = targetPackage
                        ) { msg ->
                            statusBanner = msg
                        }
                    }
                )

                NeumoActionButton(
                    label = "↻ Đọc lại",
                    accentColor = Color(0xFF334155),
                    onClick = { refreshStates() }
                )
            }
        }

        // Hàng tab: Quyền ứng dụng | AppOps + trạng thái
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Quyền ứng dụng", "AppOps").forEach { tab ->
                    val active = selectedTab == tab
                    var focused by remember { mutableStateOf(false) }

                    Surface(
                        color = if (active) Color(0xFFFFF4E8) else Color(0xFFE9EEF5),
                        border = BorderStroke(
                            width = if (focused) 2.dp else 1.dp,
                            color = when {
                                focused -> Color(0xFFB45309)
                                active -> Color(0xFFF59E0B)
                                else -> Color(0xFFD6DEE9)
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { selectedTab = tab }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(16.dp)
                                        .background(Color(0xFFB45309), RoundedCornerShape(2.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = tab,
                                color = if (active) Color(0xFF9A3412) else Color(0xFF334155),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            Text(
                text = statusBanner,
                color = Color(0xFF475569),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = "${visibleItems.size} quyền khai báo",
            color = Color(0xFF64748B),
            fontSize = 12.sp
        )

        // Danh sách thẻ quyền
        LazyColumn(
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(visibleItems, key = { it.key }) { item ->
                val currentStatus = statesMap[item.key] ?: "Mặc định"

                Surface(
                    color = Color(0xFFEEF2F7),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.title,
                            color = Color(0xFF1E293B),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = currentStatus,
                                color = Color(0xFF9A3412),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(end = 6.dp)
                            )

                            if (item.isAppOpsOnly && item.adbDefaultCmd != null) {
                                NeumoPillButton(
                                    label = "✓ Cho phép",
                                    highlighted = true,
                                    onClick = {
                                        statesMap[item.key] = "Cho phép"
                                        AdbPermissionHelper.executeSingleCommand(item.adbGrantCmd) { _, msg ->
                                            statusBanner = "${item.title}: $msg"
                                        }
                                    }
                                )
                                NeumoPillButton(
                                    label = "Chặn",
                                    highlighted = false,
                                    onClick = {
                                        statesMap[item.key] = "Chặn"
                                        AdbPermissionHelper.executeSingleCommand(item.adbRevokeCmd) { _, msg ->
                                            statusBanner = "${item.title}: $msg"
                                        }
                                    }
                                )
                                NeumoPillButton(
                                    label = "Mặc định",
                                    highlighted = false,
                                    onClick = {
                                        statesMap[item.key] = "Mặc định"
                                        AdbPermissionHelper.executeSingleCommand(item.adbDefaultCmd) { _, msg ->
                                            statusBanner = "${item.title}: $msg"
                                        }
                                    }
                                )
                            } else {
                                NeumoPillButton(
                                    label = "✓ Cấp quyền",
                                    highlighted = true,
                                    onClick = {
                                        statesMap[item.key] = "✓ Đã cấp"
                                        AdbPermissionHelper.executeSingleCommand(item.adbGrantCmd) { _, msg ->
                                            statusBanner = "${item.title}: $msg"
                                        }
                                    }
                                )
                                NeumoPillButton(
                                    label = "Thu hồi",
                                    highlighted = false,
                                    onClick = {
                                        statesMap[item.key] = "Mặc định"
                                        AdbPermissionHelper.executeSingleCommand(item.adbRevokeCmd) { _, msg ->
                                            statusBanner = "${item.title}: $msg"
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeumoActionButton(
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        color = Color(0xFFE9EEF5),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) accentColor else Color(0xFFD5DEE9)
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (focused) accentColor else Color(0xFF1E293B),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun NeumoPillButton(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Surface(
        color = if (highlighted) Color(0xFFF8FAFC) else Color(0xFFE6ECF3),
        border = BorderStroke(
            width = if (focused || highlighted) 1.5.dp else 1.dp,
            color = when {
                focused -> Color(0xFF059669)
                highlighted -> Color(0xFFCBD5E1)
                else -> Color(0xFFD8E0EA)
            }
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (highlighted) Color(0xFF9A3412) else Color(0xFF475569),
            fontWeight = if (highlighted || focused) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

private fun checkTargetPermissionSafe(
    context: Context,
    targetPackage: String,
    permission: String
): Boolean {
    return try {
        context.packageManager.checkPermission(permission, targetPackage) ==
                PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }
}