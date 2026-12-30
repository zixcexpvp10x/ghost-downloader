package com.example.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ConversionEntity
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaCategory
import com.example.data.model.ThreeGpProfile
import com.example.data.model.UserSettings
import com.example.data.repository.GhostRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DownloadEngine(
    private val context: Context,
    private val repository: GhostRepository,
    private val converterEngine: MediaConverterEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    companion object {
        const val CHANNEL_ID = "ghost_downloads_channel"
    }

    init {
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    suspend fun enqueue(
        title: String,
        sourceUrl: String,
        formatExt: String,
        mimeType: String,
        category: MediaCategory,
        qualityLabel: String,
        platformName: String,
        knownTotalBytes: Long = -1L,
        supportsResume: Boolean = false,
        postConvert3gpProfile: String? = null,
        postExtractM4a: Boolean = false
    ): Long {
        val targetDir = FileActionsHelper.getSubDir(context, category)
        val safeName = FileActionsHelper.sanitizeFileName(
            if (title.endsWith(".$formatExt", ignoreCase = true)) title else "$title.$formatExt",
            fallbackExt = formatExt
        )
        val targetFile = FileActionsHelper.uniqueTargetFile(targetDir, safeName)
        val id = repository.insertDownload(
            DownloadEntity(
                title = title,
                sourceUrl = sourceUrl,
                fileName = targetFile.name,
                filePath = targetFile.absolutePath,
                mimeType = mimeType,
                formatExt = formatExt,
                category = category.name,
                qualityLabel = qualityLabel,
                platformName = platformName,
                status = DownloadStatus.QUEUED.name,
                totalBytes = knownTotalBytes,
                supportsResume = supportsResume,
                postConvert3gpProfile = postConvert3gpProfile,
                postExtractM4a = postExtractM4a
            )
        )
        scheduleNext()
        return id
    }

    fun pause(id: Long) {
        scope.launch {
            activeJobs.remove(id)?.cancel(CancellationException("Paused by user"))
            repository.updateDownloadStatus(id, DownloadStatus.PAUSED.name)
            scheduleNext()
        }
    }

    fun resume(id: Long) {
        scope.launch {
            val item = repository.getDownloadById(id) ?: return@launch
            if (item.status == DownloadStatus.PAUSED.name || item.status == DownloadStatus.FAILED.name || item.status == DownloadStatus.CANCELLED.name) {
                repository.updateDownloadStatus(id, DownloadStatus.QUEUED.name, error = null)
                scheduleNext()
            }
        }
    }

    fun cancel(id: Long) {
        scope.launch {
            activeJobs.remove(id)?.cancel(CancellationException("Cancelled by user"))
            val item = repository.getDownloadById(id)
            if (item != null) {
                val partFile = File("${item.filePath}.part")
                if (partFile.exists()) partFile.delete()
                repository.updateDownloadStatus(id, DownloadStatus.CANCELLED.name, error = null)
            }
            scheduleNext()
        }
    }

    fun pauseAll() {
        scope.launch {
            val active = repository.getActiveDownloads()
            active.forEach { entity ->
                if (entity.status == DownloadStatus.DOWNLOADING.name || entity.status == DownloadStatus.QUEUED.name) {
                    activeJobs.remove(entity.id)?.cancel(CancellationException("Paused all"))
                    repository.updateDownloadStatus(entity.id, DownloadStatus.PAUSED.name)
                }
            }
        }
    }

    fun resumeAll() {
        scope.launch {
            val active = repository.getActiveDownloads()
            active.forEach { entity ->
                if (entity.status == DownloadStatus.PAUSED.name) {
                    repository.updateDownloadStatus(entity.id, DownloadStatus.QUEUED.name)
                }
            }
            scheduleNext()
        }
    }

    fun scheduleNext() {
        scope.launch {
            val settings = repository.settings.first()
            val maxSlots = settings.maxConcurrentDownloads.coerceIn(1, 5)
            val activeNow = activeJobs.entries.count { it.value.isActive }
            val available = maxSlots - activeNow
            if (available <= 0) return@launch

            val queued = repository.getActiveDownloads()
                .filter { it.status == DownloadStatus.QUEUED.name && !activeJobs.containsKey(it.id) }
                .take(available)

            queued.forEach { entity ->
                if (settings.wifiOnly && !isOnWifi()) {
                    repository.updateDownloadStatus(
                        entity.id,
                        DownloadStatus.PAUSED.name,
                        error = "Waiting for Wi-Fi (Wi-Fi Only is enabled in Settings)"
                    )
                } else {
                    startDownloadJob(entity, settings)
                }
            }
        }
    }

    private fun isOnWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private fun startDownloadJob(entity: DownloadEntity, settings: UserSettings) {
        val job = scope.launch {
            try {
                executeRealDownload(entity, settings)
            } finally {
                activeJobs.remove(entity.id)
                scheduleNext()
            }
        }
        activeJobs[entity.id] = job
    }

    private suspend fun executeRealDownload(entity: DownloadEntity, settings: UserSettings) {
        if (!FileActionsHelper.isSafeHttpUrl(entity.sourceUrl) || entity.sourceUrl.startsWith("http://", true)) {
            repository.updateDownloadStatus(entity.id, DownloadStatus.FAILED.name, "Only secure HTTPS media URLs are supported.")
            return
        }

        repository.updateDownloadStatus(entity.id, DownloadStatus.DOWNLOADING.name, error = null)

        val finalFile = File(entity.filePath)
        finalFile.parentFile?.mkdirs()
        val partFile = File("${entity.filePath}.part")
        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        val reqBuilder = Request.Builder()
            .url(entity.sourceUrl)
            .header("User-Agent", "GhostDownloader/1.0 (Android)")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        try {
            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    // Retry once from 0 if server rejected Range header (416).
                    if (response.code == 416 && existingBytes > 0L) {
                        partFile.delete()
                        existingBytes = 0L
                        executeRealDownload(entity.copy(downloadedBytes = 0L), settings)
                        return
                    }
                    repository.updateDownloadStatus(
                        entity.id,
                        DownloadStatus.FAILED.name,
                        "Server returned HTTP ${response.code}"
                    )
                    return
                }

                val isResumed206 = response.code == 206
                val appendMode = isResumed206 && existingBytes > 0L
                if (!appendMode && existingBytes > 0L) {
                    existingBytes = 0L
                }

                val supportsResume = isResumed206 || response.headers["Accept-Ranges"]?.contains("bytes", true) == true
                val body = response.body ?: run {
                    repository.updateDownloadStatus(entity.id, DownloadStatus.FAILED.name, "Empty response body")
                    return
                }

                val contentRangeTotal = response.headers["Content-Range"]?.substringAfter('/')?.toLongOrNull() ?: -1L
                val totalBytes = when {
                    contentRangeTotal > 0L -> contentRangeTotal
                    body.contentLength() > 0L -> existingBytes + body.contentLength()
                    entity.totalBytes > 0L -> entity.totalBytes
                    else -> -1L
                }

                var downloaded = existingBytes
                var lastReportTime = System.currentTimeMillis()
                var bytesSinceReport = 0L
                val buffer = ByteArray(16 * 1024)

                FileOutputStream(partFile, appendMode).use { output ->
                    body.byteStream().use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            bytesSinceReport += read

                            val now = System.currentTimeMillis()
                            val elapsedMs = now - lastReportTime
                            if (elapsedMs >= 250L) {
                                val speed = (bytesSinceReport * 1000L) / elapsedMs.coerceAtLeast(1L)
                                repository.updateDownloadProgress(
                                    id = entity.id,
                                    downloaded = downloaded,
                                    total = totalBytes,
                                    speed = speed,
                                    supportsResume = supportsResume
                                )
                                lastReportTime = now
                                bytesSinceReport = 0L
                            }
                        }
                    }
                    output.flush()
                }

                if (finalFile.exists()) finalFile.delete()
                val renamed = partFile.renameTo(finalFile)
                val finalPath = if (renamed) finalFile.absolutePath else partFile.absolutePath
                val finalSize = File(finalPath).length()

                repository.markDownloadCompleted(
                    id = entity.id,
                    downloaded = finalSize,
                    total = if (totalBytes > 0L) maxOf(totalBytes, finalSize) else finalSize,
                    filePath = finalPath,
                    fileName = File(finalPath).name
                )

                if (settings.notificationsEnabled) {
                    postCompletedNotification(entity.title, FileActionsHelper.formatBytes(finalSize))
                }

                // Optional post-download real conversion / extraction triggered by user choice
                if (!entity.postConvert3gpProfile.isNullOrBlank() && entity.category == MediaCategory.VIDEO.name) {
                    val profile = ThreeGpProfile.fromName(entity.postConvert3gpProfile)
                    val converted = converterEngine.convertFileTo3gp(
                        sourceFile = File(finalPath),
                        displayTitle = entity.title,
                        profile = profile
                    )
                    if (converted != null) {
                        repository.insertConversion(
                            ConversionEntity(
                                sourceTitle = entity.title,
                                outputFileName = converted.name,
                                outputPath = converted.absolutePath,
                                formatLabel = profile.shortLabel,
                                mimeType = "video/3gpp",
                                sizeBytes = converted.length()
                            )
                        )
                    }
                } else if (entity.postExtractM4a && entity.category == MediaCategory.VIDEO.name) {
                    val extracted = converterEngine.extractAudioM4a(
                        sourceFile = File(finalPath),
                        displayTitle = entity.title
                    )
                    if (extracted != null) {
                        repository.insertConversion(
                            ConversionEntity(
                                sourceTitle = entity.title,
                                outputFileName = extracted.name,
                                outputPath = extracted.absolutePath,
                                formatLabel = "M4A Audio",
                                mimeType = "audio/mp4",
                                sizeBytes = extracted.length()
                            )
                        )
                    }
                }
            }
        } catch (ce: CancellationException) {
            // Leave status controlled by pause()/cancel()
            throw ce
        } catch (e: Exception) {
            repository.updateDownloadStatus(
                entity.id,
                DownloadStatus.FAILED.name,
                e.localizedMessage ?: "Network transfer interrupted"
            )
        }
    }

    private fun postCompletedNotification(title: String, sizeLabel: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Download complete")
                .setContentText("$title ($sizeLabel)")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(title.hashCode(), notification)
        } catch (_: Exception) {
            // Ignore notification errors on restricted devices
        }
    }
}
