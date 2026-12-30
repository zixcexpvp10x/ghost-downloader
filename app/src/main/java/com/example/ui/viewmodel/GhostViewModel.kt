package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GhostApp
import com.example.data.local.BookmarkEntity
import com.example.data.local.ConversionEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.model.ActiveConversionState
import com.example.data.model.AnalyzedStream
import com.example.data.model.AudioFormat
import com.example.data.model.DownloadStatus
import com.example.data.model.LinkAnalysisResult
import com.example.data.model.MediaCategory
import com.example.data.model.OpenMediaPreset
import com.example.data.model.ThreeGpProfile
import com.example.data.model.UserSettings
import com.example.data.model.VideoQuality
import com.example.engine.FileActionsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Analyzing : AnalysisUiState
    data class Result(val data: LinkAnalysisResult) : AnalysisUiState
}

data class StorageStats(
    val videoBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val threeGpBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val rootPath: String = ""
) {
    val totalBytes: Long get() = videoBytes + audioBytes + threeGpBytes + cacheBytes
}

data class SniffedMediaItem(
    val url: String,
    val label: String,
    val ext: String,
    val mimeType: String,
    val category: MediaCategory
)

class GhostViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as GhostApp).container
    private val repo = container.repository
    private val analyzer = container.analyzerService
    private val downloader = container.downloadEngine
    private val converter = container.converterEngine

    val downloads: StateFlow<List<DownloadEntity>> = repo.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repo.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = repo.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistItems: StateFlow<List<PlaylistItemEntity>> = repo.playlistItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversions: StateFlow<List<ConversionEntity>> = repo.conversions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val conversionState: StateFlow<ActiveConversionState> = converter.state

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _selectedVideoQuality = MutableStateFlow(VideoQuality.P720)
    val selectedVideoQuality: StateFlow<VideoQuality> = _selectedVideoQuality.asStateFlow()

    private val _selectedAudioFormat = MutableStateFlow(AudioFormat.M4A)
    val selectedAudioFormat: StateFlow<AudioFormat> = _selectedAudioFormat.asStateFlow()

    private val _selected3gpProfile = MutableStateFlow(ThreeGpProfile.QCIF_144P)
    val selected3gpProfile: StateFlow<ThreeGpProfile> = _selected3gpProfile.asStateFlow()

    private val _analysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private val _browserUrl = MutableStateFlow("https://commons.wikimedia.org/wiki/Main_Page")
    val browserUrl: StateFlow<String> = _browserUrl.asStateFlow()

    private val _sniffedMedia = MutableStateFlow<List<SniffedMediaItem>>(emptyList())
    val sniffedMedia: StateFlow<List<SniffedMediaItem>> = _sniffedMedia.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _selectedLibraryTab = MutableStateFlow(0)
    val selectedLibraryTab: StateFlow<Int> = _selectedLibraryTab.asStateFlow()

    private val _selectedDownloadsTab = MutableStateFlow(0)
    val selectedDownloadsTab: StateFlow<Int> = _selectedDownloadsTab.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    init {
        refreshStorageStats()
        viewModelScope.launch {
            settings.collect { s ->
                _selectedVideoQuality.value = s.defaultVideoQuality
                _selectedAudioFormat.value = s.defaultAudioFormat
                _selected3gpProfile.value = s.defaultThreeGpProfile
            }
        }
    }

    fun emitMessage(msg: String) {
        _snackbar.tryEmit(msg)
    }

    fun setUrlInput(value: String) {
        _urlInput.value = value
    }

    fun clearAnalysis() {
        _urlInput.value = ""
        _analysisState.value = AnalysisUiState.Idle
    }

    fun selectVideoQuality(q: VideoQuality) {
        _selectedVideoQuality.value = q
    }

    fun selectAudioFormat(f: AudioFormat) {
        _selectedAudioFormat.value = f
    }

    fun select3gpProfile(p: ThreeGpProfile) {
        _selected3gpProfile.value = p
    }

    fun setLibraryTab(tabIndex: Int) {
        _selectedLibraryTab.value = tabIndex.coerceIn(0, 2)
    }

    fun setDownloadsTab(tabIndex: Int) {
        _selectedDownloadsTab.value = tabIndex.coerceIn(0, 1)
    }

    fun setBrowserUrl(url: String) {
        val normalized = FileActionsHelper.normalizeUserUrl(url)
        if (normalized.isNotBlank()) {
            _browserUrl.value = normalized
        }
    }

    fun clearSniffedMedia() {
        _sniffedMedia.value = emptyList()
    }

    fun recordSniffedMedia(url: String, mimeHint: String? = null) {
        if (!url.startsWith("https://", true)) return
        val lower = url.lowercase()
        // Do not sniff restricted/DRM platform segments or ad beacons.
        val blockedHosts = listOf("googlevideo.com", "youtube.com", "doubleclick", "fbcdn.net", "cdninstagram.com", "tiktokcdn")
        if (blockedHosts.any { lower.contains(it) }) return
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        val ext = path.substringAfterLast('.', "")
        val mediaExts = setOf("mp4", "webm", "m4a", "mp3", "3gp", "aac", "ogg", "wav")
        val isMediaMime = mimeHint?.lowercase()?.let { it.startsWith("video/") || it.startsWith("audio/") } == true
        if (ext !in mediaExts && !isMediaMime) return
        val resolvedExt = if (ext in mediaExts) ext else "mp4"
        val resolvedMime = mimeHint ?: FileActionsHelper.guessMimeType("media.$resolvedExt")
        val category = FileActionsHelper.guessCategory(resolvedMime, resolvedExt)
        val label = path.substringAfterLast('/').ifBlank { "media.$resolvedExt" }
        val newItem = SniffedMediaItem(url, label, resolvedExt, resolvedMime, category)
        _sniffedMedia.update { current ->
            (listOf(newItem) + current.filterNot { it.url == url }).take(12)
        }
    }

    fun analyzeUrl(rawUrl: String = _urlInput.value) {
        val target = rawUrl.trim()
        if (target.isBlank()) {
            emitMessage("Paste an authorized media URL first.")
            return
        }
        _urlInput.value = target
        _analysisState.value = AnalysisUiState.Analyzing
        viewModelScope.launch {
            val result = analyzer.analyze(target)
            _analysisState.value = AnalysisUiState.Result(result)
        }
    }

    fun pasteFromClipboard() {
        val clip = FileActionsHelper.readClipboardText(getApplication())
        if (clip.isNullOrBlank()) {
            emitMessage("Clipboard is empty.")
            return
        }
        val extracted = analyzer.extractFirstUrl(clip)
        _urlInput.value = extracted
        if (settings.value.autoAnalyzeClipboard && FileActionsHelper.isSafeHttpUrl(extracted)) {
            analyzeUrl(extracted)
        } else {
            emitMessage("URL pasted. Tap Analyze to inspect inside the app.")
        }
    }

    fun pasteAndAnalyzeFromClipboard() {
        pasteFromClipboard()
    }

    fun enqueueStream(
        stream: AnalyzedStream,
        title: String,
        platformName: String,
        qualityLabel: String,
        autoConvert3gp: ThreeGpProfile? = null,
        autoExtractM4a: Boolean = false
    ) {
        viewModelScope.launch {
            downloader.enqueue(
                title = title,
                sourceUrl = stream.url,
                formatExt = stream.formatExt,
                mimeType = stream.mimeType,
                category = stream.category,
                qualityLabel = qualityLabel,
                platformName = platformName,
                knownTotalBytes = stream.sizeBytes,
                supportsResume = stream.supportsResume,
                postConvert3gpProfile = autoConvert3gp?.name,
                postExtractM4a = autoExtractM4a
            )
            val extra = when {
                autoConvert3gp != null -> " → auto ${autoConvert3gp.shortLabel}"
                autoExtractM4a -> " → auto M4A"
                else -> ""
            }
            emitMessage("Queued: $title$extra")
            _selectedDownloadsTab.value = 0
        }
    }

    fun enqueuePreset(preset: OpenMediaPreset, autoConvert3gp: ThreeGpProfile? = null, autoExtractM4a: Boolean = false) {
        val ext = preset.formatLabel.lowercase()
        val mime = if (ext == "mp3") "audio/mpeg" else "video/mp4"
        viewModelScope.launch {
            downloader.enqueue(
                title = preset.title,
                sourceUrl = preset.url,
                formatExt = ext,
                mimeType = mime,
                category = preset.category,
                qualityLabel = preset.qualityLabel,
                platformName = preset.creator,
                postConvert3gpProfile = autoConvert3gp?.name,
                postExtractM4a = autoExtractM4a
            )
            emitMessage("Queued real download: ${preset.title}")
            _selectedDownloadsTab.value = 0
        }
    }

    fun enqueueSniffedMedia(item: SniffedMediaItem) {
        viewModelScope.launch {
            downloader.enqueue(
                title = item.label.substringBeforeLast('.'),
                sourceUrl = item.url,
                formatExt = item.ext,
                mimeType = item.mimeType,
                category = item.category,
                qualityLabel = if (item.category == MediaCategory.AUDIO) "Audio" else _selectedVideoQuality.value.shortLabel,
                platformName = "Smart Browser"
            )
            emitMessage("Queued from Browser: ${item.label}")
        }
    }

    // Download Controls
    fun pauseDownload(id: Long) = downloader.pause(id)
    fun resumeDownload(id: Long) = downloader.resume(id)
    fun cancelDownload(id: Long) = downloader.cancel(id)
    fun pauseAll() {
        downloader.pauseAll()
        emitMessage("Paused active queue.")
    }
    fun resumeAll() {
        downloader.resumeAll()
        emitMessage("Resuming paused downloads.")
    }
    fun clearFailedAndCancelled() {
        viewModelScope.launch {
            repo.clearFailedAndCancelled()
            emitMessage("Cleared failed and cancelled entries.")
        }
    }
    fun deleteDownloadAndFile(entity: DownloadEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            downloader.cancel(entity.id)
            File(entity.filePath).takeIf { it.exists() }?.delete()
            File("${entity.filePath}.part").takeIf { it.exists() }?.delete()
            repo.deleteDownload(entity.id)
            refreshStorageStats()
            emitMessage("Deleted ${entity.title}")
        }
    }

    // Bookmarks
    fun toggleBookmark(title: String, url: String, platformName: String) {
        viewModelScope.launch {
            val added = repo.toggleBookmark(title, url, platformName)
            emitMessage(if (added) "Saved to bookmarks" else "Removed from bookmarks")
        }
    }
    fun addBookmark(title: String, url: String, platformName: String, note: String = "") {
        viewModelScope.launch {
            val normalized = FileActionsHelper.normalizeUserUrl(url)
            if (normalized.isBlank() || !FileActionsHelper.isSafeHttpUrl(normalized)) {
                emitMessage("Enter a valid http/https URL.")
                return@launch
            }
            repo.addBookmark(title, normalized, platformName, note)
            emitMessage("Bookmark added.")
        }
    }
    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repo.deleteBookmark(id)
            emitMessage("Bookmark removed.")
        }
    }

    // Playlists
    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createPlaylist(name, description)
            emitMessage("Created playlist: $name")
        }
    }
    fun renamePlaylist(playlist: PlaylistEntity, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.renamePlaylist(playlist, name, description)
            emitMessage("Updated playlist.")
        }
    }
    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            repo.deletePlaylist(id)
            emitMessage("Playlist deleted.")
        }
    }
    fun addItemToPlaylist(
        playlistId: Long,
        title: String,
        url: String,
        formatExt: String,
        qualityLabel: String,
        category: MediaCategory,
        mimeType: String,
        localFilePath: String? = null
    ) {
        viewModelScope.launch {
            repo.addItemToPlaylist(
                PlaylistItemEntity(
                    playlistId = playlistId,
                    title = title,
                    sourceUrl = url,
                    formatExt = formatExt,
                    qualityLabel = qualityLabel,
                    category = category.name,
                    mimeType = mimeType,
                    localFilePath = localFilePath
                )
            )
            emitMessage("Added to playlist.")
        }
    }
    fun createPlaylistAndAddItem(
        playlistName: String,
        title: String,
        url: String,
        formatExt: String,
        qualityLabel: String,
        category: MediaCategory,
        mimeType: String,
        localFilePath: String? = null
    ) {
        viewModelScope.launch {
            val id = repo.createPlaylist(playlistName, "Custom collection")
            repo.addItemToPlaylist(
                PlaylistItemEntity(
                    playlistId = id,
                    title = title,
                    sourceUrl = url,
                    formatExt = formatExt,
                    qualityLabel = qualityLabel,
                    category = category.name,
                    mimeType = mimeType,
                    localFilePath = localFilePath
                )
            )
            emitMessage("Created \"$playlistName\" & added item.")
        }
    }
    fun removePlaylistItem(itemId: Long) {
        viewModelScope.launch {
            repo.deletePlaylistItem(itemId)
            emitMessage("Removed from playlist.")
        }
    }
    fun batchDownloadPlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            val items = repo.getItemsForPlaylist(playlist.id)
            if (items.isEmpty()) {
                emitMessage("Playlist is empty.")
                return@launch
            }
            var queuedCount = 0
            items.forEach { item ->
                if (item.sourceUrl.startsWith("https://", true)) {
                    val cat = MediaCategory.entries.firstOrNull { it.name == item.category } ?: MediaCategory.VIDEO
                    downloader.enqueue(
                        title = item.title,
                        sourceUrl = item.sourceUrl,
                        formatExt = item.formatExt,
                        mimeType = item.mimeType,
                        category = cat,
                        qualityLabel = item.qualityLabel,
                        platformName = playlist.name
                    )
                    queuedCount++
                }
            }
            emitMessage("Queued $queuedCount item(s) from ${playlist.name}")
            _selectedDownloadsTab.value = 0
        }
    }

    // Real On-Device Converter (3GP & M4A)
    fun convertLocalFileTo3gp(filePath: String, title: String, profile: ThreeGpProfile) {
        viewModelScope.launch {
            val out = converter.convertFileTo3gp(File(filePath), title, profile)
            if (out != null) {
                repo.insertConversion(
                    ConversionEntity(
                        sourceTitle = title,
                        outputFileName = out.name,
                        outputPath = out.absolutePath,
                        formatLabel = profile.shortLabel,
                        mimeType = "video/3gpp",
                        sizeBytes = out.length()
                    )
                )
                refreshStorageStats()
                emitMessage("Created 3GP: ${out.name}")
            }
        }
    }

    fun extractAudioFromLocalFile(filePath: String, title: String) {
        viewModelScope.launch {
            val out = converter.extractAudioM4a(File(filePath), title)
            if (out != null) {
                repo.insertConversion(
                    ConversionEntity(
                        sourceTitle = title,
                        outputFileName = out.name,
                        outputPath = out.absolutePath,
                        formatLabel = "M4A Audio",
                        mimeType = "audio/mp4",
                        sizeBytes = out.length()
                    )
                )
                refreshStorageStats()
                emitMessage("Extracted M4A: ${out.name}")
            }
        }
    }

    fun convertPickedUriTo3gp(uri: Uri, profile: ThreeGpProfile) {
        viewModelScope.launch {
            val name = converter.resolveDisplayName(uri)
            val tempFile = converter.copyUriToTemp(uri, name)
            if (tempFile == null) {
                emitMessage("Could not read selected video.")
                return@launch
            }
            try {
                val out = converter.convertFileTo3gp(tempFile, name, profile)
                if (out != null) {
                    repo.insertConversion(
                        ConversionEntity(
                            sourceTitle = name,
                            outputFileName = out.name,
                            outputPath = out.absolutePath,
                            formatLabel = profile.shortLabel,
                            mimeType = "video/3gpp",
                            sizeBytes = out.length()
                        )
                    )
                    refreshStorageStats()
                    emitMessage("Created 3GP: ${out.name}")
                }
            } finally {
                tempFile.delete()
            }
        }
    }

    fun extractPickedUriToM4a(uri: Uri) {
        viewModelScope.launch {
            val name = converter.resolveDisplayName(uri)
            val tempFile = converter.copyUriToTemp(uri, name)
            if (tempFile == null) {
                emitMessage("Could not read selected video.")
                return@launch
            }
            try {
                val out = converter.extractAudioM4a(tempFile, name)
                if (out != null) {
                    repo.insertConversion(
                        ConversionEntity(
                            sourceTitle = name,
                            outputFileName = out.name,
                            outputPath = out.absolutePath,
                            formatLabel = "M4A Audio",
                            mimeType = "audio/mp4",
                            sizeBytes = out.length()
                        )
                    )
                    refreshStorageStats()
                    emitMessage("Extracted M4A: ${out.name}")
                }
            } finally {
                tempFile.delete()
            }
        }
    }

    fun cancelConversion() = converter.cancelCurrent()
    fun dismissConversionBanner() = converter.clearBanner()

    fun deleteConversion(item: ConversionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            File(item.outputPath).takeIf { it.exists() }?.delete()
            repo.deleteConversion(item.id)
            refreshStorageStats()
            emitMessage("Removed ${item.outputFileName}")
        }
    }

    // Settings
    fun updateDefaultVideoQuality(q: VideoQuality) = viewModelScope.launch { repo.setDefaultVideoQuality(q) }
    fun updateDefaultAudioFormat(f: AudioFormat) = viewModelScope.launch { repo.setDefaultAudioFormat(f) }
    fun updateDefaultThreeGpProfile(p: ThreeGpProfile) = viewModelScope.launch { repo.setDefaultThreeGpProfile(p) }
    fun updateMaxConcurrent(n: Int) = viewModelScope.launch {
        repo.setMaxConcurrentDownloads(n)
        downloader.scheduleNext()
    }
    fun updateWifiOnly(enabled: Boolean) = viewModelScope.launch {
        repo.setWifiOnly(enabled)
        if (!enabled) downloader.scheduleNext()
    }
    fun updateAutoAnalyzeClipboard(enabled: Boolean) = viewModelScope.launch { repo.setAutoAnalyzeClipboard(enabled) }
    fun updateNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { repo.setNotificationsEnabled(enabled) }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val stats = withContext(Dispatchers.IO) {
                StorageStats(
                    videoBytes = FileActionsHelper.computeFolderBytes(FileActionsHelper.getSubDir(ctx, MediaCategory.VIDEO)),
                    audioBytes = FileActionsHelper.computeFolderBytes(FileActionsHelper.getSubDir(ctx, MediaCategory.AUDIO)),
                    threeGpBytes = FileActionsHelper.computeFolderBytes(FileActionsHelper.getSubDir(ctx, MediaCategory.THREE_GP)),
                    cacheBytes = FileActionsHelper.computeFolderBytes(FileActionsHelper.getTempDir(ctx)),
                    rootPath = FileActionsHelper.getGhostRootDir(ctx).absolutePath
                )
            }
            _storageStats.value = stats
        }
    }

    fun clearTempCache() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val freed = withContext(Dispatchers.IO) {
                FileActionsHelper.clearDirectoryContents(FileActionsHelper.getTempDir(ctx))
            }
            refreshStorageStats()
            emitMessage("Cleared ${FileActionsHelper.formatBytes(freed)} of temp cache.")
        }
    }

    fun clearCompletedHistory() {
        viewModelScope.launch {
            repo.clearCompletedDownloads()
            emitMessage("Cleared download history records (files kept on disk).")
        }
    }
}
