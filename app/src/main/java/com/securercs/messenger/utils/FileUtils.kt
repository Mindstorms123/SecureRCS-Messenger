package com.securercs.messenger.utils

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore

fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "${bytes / (1024 * 1024)} MB"
    }
}

fun getRealPathFromUri(context: Context, uri: Uri): String {
    return when {
        DocumentsContract.isDocumentUri(context, uri) -> {
            val cursor = context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Images.Media.DATA),
                null,
                null,
                null
            )
            cursor?.use { c ->
                if (c.moveToFirst()) {
                    c.getString(0)
                } else {
                    uri.path ?: ""
                }
            } ?: uri.path ?: ""
        }
        uri.scheme == "content" -> {
            val cursor = context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Images.Media.DATA),
                null,
                null,
                null
            )
            cursor?.use { c ->
                if (c.moveToFirst()) {
                    c.getString(0)
                } else {
                    uri.path ?: ""
                }
            } ?: uri.path ?: ""
        }
        uri.scheme == "file" -> uri.path ?: ""
        else -> ""
    }
}

fun getMimeType(uri: Uri): String {
    val path = uri.toString().lowercase()
    return when {
        path.endsWith(".jpg") || path.endsWith(".jpeg") -> "image/jpeg"
        path.endsWith(".png") -> "image/png"
        path.endsWith(".gif") -> "image/gif"
        path.endsWith(".mp4") -> "video/mp4"
        path.endsWith(".mp3") -> "audio/mpeg"
        else -> "*/*"
    }
}
