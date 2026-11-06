package com.xiaomi.vtvmitv

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

object LocalAdbManager {

    private const val TAG = "LocalAdbManager"
    private const val ADB_PORT = 5555
    private const val HOST = "127.0.0.1"

    // CẤP QUYỀN TRỰC TIẾP CHO PACKAGE HIỆN TẠI
    private val SETUP_COMMANDS = listOf(
        "pm grant com.voicevtv.mitv android.permission.RECORD_AUDIO",
        "pm grant com.xiaomi.vtvmitv android.permission.RECORD_AUDIO",
        "pm grant com.google.android.katniss android.permission.RECORD_AUDIO"
    )

    suspend fun autoGrantPermissions(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (executeViaLocalShell(SETUP_COMMANDS)) {
            Log.d(TAG, "Cấp quyền thành công qua local shell.")
            return@withContext true
        }
        return@withContext executeViaAdbSocket(SETUP_COMMANDS)
    }

    private fun executeViaLocalShell(commands: List<String>): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("sh")
            val outputStream = process.outputStream
            for (cmd in commands) {
                outputStream.write("$cmd\n".toByteArray())
                outputStream.flush()
            }
            outputStream.write("exit\n".toByteArray())
            outputStream.flush()
            process.waitFor() == 0
        } catch (_: Throwable) {
            false
        }
    }

    private fun executeViaAdbSocket(commands: List<String>): Boolean {
        var socket: Socket? = null
        return try {
            socket = Socket()
            socket.connect(InetSocketAddress(HOST, ADB_PORT), 3000)

            val out: OutputStream = socket.getOutputStream()
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

            for (cmd in commands) {
                out.write("$cmd\n".toByteArray())
                out.flush()
            }

            Thread.sleep(300)
            true
        } catch (e: Throwable) {
            Log.w(TAG, "Kết nối ADB 5555 thất bại: ${e.message}")
            false
        } finally {
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    fun isVoicePermissionGranted(context: Context): Boolean {
        val check = context.checkCallingOrSelfPermission(android.Manifest.permission.RECORD_AUDIO)
        return check == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}