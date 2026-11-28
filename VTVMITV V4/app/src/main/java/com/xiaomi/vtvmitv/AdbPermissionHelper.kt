package com.xiaomi.vtvmitv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.reflect.Modifier

object AdbPermissionHelper {
    private const val TAG = "AdbPermissionHelper"

    fun buildRequiredAdbCommands(
        packageName: String = "com.xiaomi.vtvmitv",
        voiceServiceComponent: String = "$packageName/.TvVoiceInteractionService"
    ): List<String> = listOf(
        "pm grant $packageName android.permission.WRITE_SECURE_SETTINGS",
        "pm grant $packageName android.permission.SYSTEM_ALERT_WINDOW",
        "pm grant $packageName android.permission.RECORD_AUDIO",
        "settings put secure voice_interaction_service $voiceServiceComponent",
        "settings put secure voice_recognition_service $voiceServiceComponent",
        "cmd appops set $packageName SYSTEM_ALERT_WINDOW allow",
        "cmd appops set $packageName RECORD_AUDIO allow",
        "cmd appops set $packageName REQUEST_INSTALL_PACKAGES allow"
    )

    val requiredAdbCommands: List<String>
        get() = buildRequiredAdbCommands()

    fun getGuideText(packageName: String = "com.xiaomi.vtvmitv"): String = buildString {
        appendLine("1. LÊN / XUỐNG: Chuyển kênh nhanh (khi ngoài lưới).")
        appendLine("2. PHÍM OK / ENTER: Mở lưới phân nhóm kênh; BACK để đóng; BẤM SANG PHẢI (▶) mở Cấp quyền.")
        appendLine("3. QUYỀN APP & VOICE:")
        appendLine("   • Quyền App: Internet, Overlay (SYSTEM_ALERT_WINDOW), Cài đặt ứng dụng.")
        appendLine("   • Quyền Voice: Micro (RECORD_AUDIO), Secure Settings, Voice/Assistant Service.")
        appendLine("4. LỆNH ADB CẤP QUYỀN NHANH:")
        buildRequiredAdbCommands(packageName).forEach { cmd ->
            appendLine("   $cmd")
        }
    }

    fun grantVoiceKanisssGoogle(
        context: Context,
        targetPackage: String = context.packageName,
        voiceServiceComponent: String = "$targetPackage/.TvVoiceInteractionService",
        openSettingsAfter: Boolean = true,
        onStatus: (String) -> Unit
    ) {
        val commands = buildRequiredAdbCommands(targetPackage, voiceServiceComponent)

        CoroutineScope(Dispatchers.Main).launch {
            onStatus("Đang gửi lệnh ADB cấp quyền Voice Kanisss Google...")

            val (adbOk, detail) = withContext(Dispatchers.IO) {
                runAdbCommandsIfAvailable(commands)
            }

            if (adbOk) {
                onStatus("Đã gửi lệnh ADB ($detail)")
            } else {
                onStatus("Chưa chạy trực tiếp ADB ($detail) — mở cài đặt hỗ trợ")
            }

            if (openSettingsAfter) {
                openVoiceOrAppSettings(context, targetPackage) { fallbackMsg ->
                    onStatus(fallbackMsg)
                }
            }
        }
    }

    fun executeSingleCommand(
        command: String,
        onResult: (Boolean, String) -> Unit
    ) {
        CoroutineScope(Dispatchers.Main).launch {
            val (ok, msg) = withContext(Dispatchers.IO) {
                runAdbCommandsIfAvailable(listOf(command))
            }
            onResult(ok, msg)
        }
    }

    private fun openVoiceOrAppSettings(
        context: Context,
        packageName: String,
        onFallback: (String) -> Unit
    ) {
        val voiceSettingsIntent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(voiceSettingsIntent)
        } catch (_: Throwable) {
            try {
                context.startActivity(appDetailsIntent)
            } catch (e: Throwable) {
                Log.w(TAG, "openVoiceOrAppSettings error: ${e.message}")
                onFallback("Không mở được màn hình cài đặt: ${e.message}")
            }
        }
    }

    private fun runAdbCommandsIfAvailable(commands: List<String>): Pair<Boolean, String> {
        return try {
            val clazz = LocalAdbManager::class.java
            val method = clazz.declaredMethods.firstOrNull { m ->
                val name = m.name.lowercase()
                (name.contains("exec") || name.contains("run") || name.contains("shell")) &&
                        m.parameterTypes.size == 1 &&
                        m.parameterTypes[0] == String::class.java
            } ?: return false to "Không tìm thấy hàm chạy lệnh trong LocalAdbManager"

            method.isAccessible = true
            val isStatic = Modifier.isStatic(method.modifiers)
            val instance = if (isStatic) {
                null
            } else {
                try {
                    clazz.getField("INSTANCE").get(null)
                } catch (_: Throwable) {
                    null
                }
            }

            var executedCount = 0
            commands.forEach { cmd ->
                method.invoke(instance, cmd)
                executedCount++
            }
            true to "$executedCount lệnh cho $clazz.simpleName"
        } catch (e: Throwable) {
            Log.w(TAG, "runAdbCommandsIfAvailable error: ${e.message}")
            false to (e.message ?: "Lỗi thực thi ADB")
        }
    }
}