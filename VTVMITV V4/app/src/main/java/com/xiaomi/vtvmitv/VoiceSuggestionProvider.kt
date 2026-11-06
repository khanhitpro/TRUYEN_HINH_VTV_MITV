package com.xiaomi.vtvmitv

import android.app.SearchManager
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.BaseColumns

class VoiceSuggestionProvider : ContentProvider() {

    private companion object {
        const val PREFS_NAME = "vtvmitv_playlist_pref"
        const val KEY_CACHED_M3U = "cached_m3u_content"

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
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val matrixCursor = MatrixCursor(
            arrayOf(
                BaseColumns._ID,
                SearchManager.SUGGEST_COLUMN_TEXT_1,
                SearchManager.SUGGEST_COLUMN_TEXT_2,
                SearchManager.SUGGEST_COLUMN_ICON_1,
                SearchManager.SUGGEST_COLUMN_INTENT_DATA_ID
            )
        )

        val context = context ?: return matrixCursor

        // Đọc danh sách kênh an toàn từ SharedPreferences cache
        val channels = loadChannelsFromCache(context)
        if (channels.isEmpty()) return matrixCursor

        val query = if (uri.pathSegments.isNotEmpty() && uri.lastPathSegment != SearchManager.SUGGEST_URI_PATH_QUERY) {
            uri.lastPathSegment?.trim()?.lowercase() ?: ""
        } else {
            selectionArgs?.firstOrNull()?.trim()?.lowercase() ?: ""
        }

        val filtered = if (query.isEmpty() || query == "vtv" || query == "truyen hinh") {
            channels
        } else {
            channels.filter { channel ->
                val name = channel.name.lowercase()
                name.contains(query) || query.contains(name) ||
                        name.replace(" ", "").contains(query.replace(" ", ""))
            }
        }

        filtered.forEachIndexed { index, channel ->
            val logoResId = try {
                LauncherChannelBridge.getLocalLogoResId(context, channel.name)
            } catch (_: Throwable) { 0 }

            val iconUri = if (logoResId != 0) {
                "android.resource://${context.packageName}/$logoResId"
            } else {
                "android.resource://${context.packageName}/${R.drawable.ic_app_mitv}"
            }

            matrixCursor.addRow(
                arrayOf(
                    index.toLong(),
                    channel.name,
                    "Truyền Hình VTV MITV",
                    iconUri,
                    channel.name
                )
            )
        }

        return matrixCursor
    }

    private fun loadChannelsFromCache(context: Context): List<Channel> {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val m3uContent = prefs.getString(KEY_CACHED_M3U, null) ?: DEFAULT_M3U_BACKUP
            M3UParser.parse(m3uContent)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    override fun getType(uri: Uri): String {
        return SearchManager.SUGGEST_MIME_TYPE
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}