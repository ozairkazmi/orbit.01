package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.google.firebase.Timestamp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

fun formatRelativeTime(timestamp: Timestamp?): String {
    val timeMs = timestamp?.toDate()?.time ?: return "just now"
    val diffSec = ((System.currentTimeMillis() - timeMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "just now"
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86400L -> "${diffSec / 3600L}h"
        diffSec < 604800L -> "${diffSec / 86400L}d"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timeMs))
    }
}

fun formatJoinDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(date)
}

fun copyPickerMediaToAppStorage(context: Context, uri: Uri, extension: String): String? {
    return try {
        val dir = File(context.filesDir, "orbit_media").apply { mkdirs() }
        val file = File(dir, "media_${UUID.randomUUID()}.$extension")
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(file).toString()
    } catch (e: Exception) {
        Log.w("OrbitMedia", "Failed to copy picked media: ${e.message}")
        null
    }
}

fun shareTextContent(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share via"))
}
