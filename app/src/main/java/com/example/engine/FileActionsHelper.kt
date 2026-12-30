package com.example.engine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.data.model.MediaCategory
import java.io.File
import java.net.URI
import java.util.Locale

object FileActionsHelper {

    fun getGhostRootDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "media")
        return File(base, "GhostDownloader").apply { mkdirs() }
    }

    fun getSubDir(context: Context, category: MediaCategory): File {
        val folderName = when (category) {
            MediaCategory.VIDEO -> "Video"
            MediaCategory.AUDIO -> "Audio"
            MediaCategory.THREE_GP -> "3GP"
            MediaCategory.OTHER -> "Files"
        }
        return File(getGhostRootDir(context), folderName).apply { mkdirs() }
    }

    fun getTempDir(context: Context): File {
        return File(context.cacheDir, "ghost_temp").apply { mkdirs() }
    }

    fun sanitizeFileName(raw: String, fallbackExt: String = "bin"): String {
        val cleaned = raw
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            .trim()
            .trim('.')
            .replace(Regex("\\s+"), "_")
            .take(80)
            .ifBlank { "ghost_media_${System.currentTimeMillis()}" }
        return if (cleaned.contains('.')) cleaned else "$cleaned.$fallbackExt"
    }

    fun uniqueTargetFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_${index}${ext}")
            index++
        }
        return candidate
    }

    fun isSafeHttpUrl(raw: String): Boolean {
        return try {
            val uri = URI(raw.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeUserUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else if (trimmed.contains('.') && !trimmed.contains(' ')) {
            "https://$trimmed"
        } else {
            "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "Unknown size"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "—"
        return "${formatBytes(bytesPerSec)}/s"
    }

    fun formatEta(remainingBytes: Long, speedBytesPerSec: Long): String {
        if (remainingBytes <= 0L || speedBytesPerSec <= 0L) return "—"
        val secs = (remainingBytes / speedBytesPerSec).coerceAtLeast(1L)
        return when {
            secs < 60L -> "${secs}s"
            secs < 3600L -> "${secs / 60}m ${secs % 60}s"
            else -> "${secs / 3600}h ${(secs % 3600) / 60}m"
        }
    }

    fun readClipboardText(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun computeFolderBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearDirectoryContents(dir: File): Long {
        if (!dir.exists()) return 0L
        var freed = 0L
        dir.listFiles()?.forEach { child ->
            freed += if (child.isDirectory) {
                val size = computeFolderBytes(child)
                child.deleteRecursively()
                size
            } else {
                val len = child.length()
                if (child.delete()) len else 0L
            }
        }
        return freed
    }

    fun openFile(context: Context, filePath: String, mimeType: String): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val resolvedMime = mimeType.ifBlank { guessMimeType(file.name) }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, resolvedMime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open with"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareFile(context: Context, filePath: String, mimeType: String): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val resolvedMime = mimeType.ifBlank { guessMimeType(file.name) }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = resolvedMime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share media").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareText(context: Context, text: String, subject: String = "Shared link") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun exportToPublicDownloads(context: Context, filePath: String, mimeType: String): Boolean {
        val src = File(filePath)
        if (!src.exists()) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, src.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { guessMimeType(src.name) })
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/GhostDownloader")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
                resolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                } ?: return false
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "m3u8" -> "application/vnd.apple.mpegurl"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    fun guessCategory(mimeType: String, ext: String): MediaCategory {
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        val lowerExt = ext.lowercase(Locale.ROOT)
        return when {
            lowerExt == "3gp" || lowerMime == "video/3gpp" -> MediaCategory.THREE_GP
            lowerMime.startsWith("audio/") || lowerExt in setOf("mp3", "m4a", "aac", "ogg", "wav", "flac") -> MediaCategory.AUDIO
            lowerMime.startsWith("video/") || lowerExt in setOf("mp4", "webm", "mkv", "mov", "avi", "m3u8") -> MediaCategory.VIDEO
            else -> MediaCategory.OTHER
        }
    }
}
