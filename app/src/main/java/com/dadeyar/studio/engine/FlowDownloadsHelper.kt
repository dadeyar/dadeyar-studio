package com.dadeyar.studio.engine

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RecentDeviceVideo(
    val uri: Uri,
    val displayName: String,
    val durationSec: Float
)

/**
 * Queries recent MP4 videos on the tablet (such as Google Flow clips downloaded in Chrome)
 * so the user can attach them to shots with a single tap.
 */
object FlowDownloadsHelper {

    suspend fun getRecentVideos(context: Context, limit: Int = 12): List<RecentDeviceVideo> =
        withContext(Dispatchers.IO) {
            val list = mutableListOf<RecentDeviceVideo>()
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION
            )
            runCatching {
                context.contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                    while (cursor.moveToNext() && list.size < limit) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: "video.mp4"
                        val durMs = cursor.getLong(durCol)
                        val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                        list.add(RecentDeviceVideo(uri = uri, displayName = name, durationSec = durMs / 1000f))
                    }
                }
            }
            list
        }
}
