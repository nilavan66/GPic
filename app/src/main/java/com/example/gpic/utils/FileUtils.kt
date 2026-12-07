package com.example.gpic.utils

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.net.toUri
import java.util.Locale

object FileUtils {

    fun formatSize(sizeBytes: Long): String {
        if (sizeBytes <= 0L) return "0 KB"
        val kb = sizeBytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale.US, "%.1f KB", kb)
        } else {
            val mb = kb / 1024.0
            String.format(Locale.US, "%.2f MB", mb)
        }
    }

    fun queryFileSize(contentResolver: ContentResolver, uri: Uri): Long {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) cursor.getLong(idx) else 0L
                } else {
                    0L
                }
            } ?: 0L
        }.getOrDefault(0L)
    }

    fun isMediaUriValid(contentResolver: ContentResolver, uriString: String): Boolean {
        return runCatching {
            val uri = uriString.toUri()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uri.authority == MediaStore.AUTHORITY) {
                val projection = arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.IS_TRASHED
                )
                val presentAndNotTrashed = contentResolver.query(
                    uri,
                    projection,
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use false
                    val trashedIdx = cursor.getColumnIndex(MediaStore.MediaColumns.IS_TRASHED)
                    val isTrashed = trashedIdx >= 0 && cursor.getInt(trashedIdx) == 1
                    !isTrashed
                } ?: false
                if (!presentAndNotTrashed) return false
            }

            contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length != 0L
            } ?: false
        }.getOrDefault(false)
    }

    fun deleteMediaUri(contentResolver: ContentResolver, uriString: String): Boolean {
        return runCatching {
            val uri = uriString.toUri()
            contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }
}
