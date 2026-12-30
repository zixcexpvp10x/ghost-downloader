package com.example.data.repository

import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.ConversionDao
import com.example.data.local.ConversionEntity
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.PlaylistDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.local.SettingsDataStore
import com.example.data.model.AudioFormat
import com.example.data.model.OpenMediaCatalog
import com.example.data.model.ThreeGpProfile
import com.example.data.model.UserSettings
import com.example.data.model.VideoQuality
import kotlinx.coroutines.flow.Flow

class GhostRepository(
    private val downloadDao: DownloadDao,
    private val bookmarkDao: BookmarkDao,
    private val playlistDao: PlaylistDao,
    private val conversionDao: ConversionDao,
    private val settingsStore: SettingsDataStore
) {
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val playlists: Flow<List<PlaylistEntity>> = playlistDao.observePlaylists()
    val playlistItems: Flow<List<PlaylistItemEntity>> = playlistDao.observeAllItems()
    val conversions: Flow<List<ConversionEntity>> = conversionDao.observeAll()
    val settings: Flow<UserSettings> = settingsStore.settingsFlow

    suspend fun seedInitialDataIfEmpty() {
        if (bookmarkDao.count() == 0) {
            bookmarkDao.insert(
                BookmarkEntity(
                    title = "Wikimedia Commons Media",
                    url = "https://commons.wikimedia.org/wiki/Main_Page",
                    platformName = "Wikimedia Commons",
                    note = "Free Creative Commons videos & audio"
                )
            )
            bookmarkDao.insert(
                BookmarkEntity(
                    title = "Internet Archive Movies",
                    url = "https://archive.org/details/movies",
                    platformName = "Internet Archive",
                    note = "Public domain films and open audio"
                )
            )
            bookmarkDao.insert(
                BookmarkEntity(
                    title = "SoundHelix Open MP3s",
                    url = "https://www.soundhelix.com/audio-examples",
                    platformName = "Open Web",
                    note = "Direct MP3 downloads for testing"
                )
            )
        }
        if (playlistDao.countPlaylists() == 0) {
            val starterId = playlistDao.insertPlaylist(
                PlaylistEntity(
                    name = "Open Media Starter",
                    description = "Ready-to-download open-licensed samples"
                )
            )
            OpenMediaCatalog.presets.forEachIndexed { idx, preset ->
                playlistDao.insertItem(
                    PlaylistItemEntity(
                        playlistId = starterId,
                        title = preset.title,
                        sourceUrl = preset.url,
                        formatExt = preset.formatLabel.lowercase(),
                        qualityLabel = preset.qualityLabel,
                        category = preset.category.name,
                        mimeType = if (preset.formatLabel.equals("MP3", true)) "audio/mpeg" else "video/mp4",
                        position = idx
                    )
                )
            }
        }
    }

    // Downloads
    suspend fun insertDownload(entity: DownloadEntity): Long = downloadDao.insert(entity)
    suspend fun getDownloadById(id: Long): DownloadEntity? = downloadDao.getById(id)
    suspend fun getActiveDownloads(): List<DownloadEntity> = downloadDao.getActiveList()
    suspend fun updateDownload(entity: DownloadEntity) = downloadDao.update(entity)
    suspend fun updateDownloadStatus(id: Long, status: String, error: String? = null) =
        downloadDao.updateStatus(id, status, error)
    suspend fun updateDownloadProgress(id: Long, downloaded: Long, total: Long, speed: Long, supportsResume: Boolean) =
        downloadDao.updateProgress(id, downloaded, total, speed, supportsResume)
    suspend fun markDownloadCompleted(id: Long, downloaded: Long, total: Long, filePath: String, fileName: String) =
        downloadDao.markCompleted(id, downloaded, total, filePath, fileName)
    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)
    suspend fun clearFailedAndCancelled() = downloadDao.clearFailedAndCancelled()
    suspend fun clearCompletedDownloads() = downloadDao.clearCompleted()

    // Bookmarks
    suspend fun addBookmark(title: String, url: String, platformName: String, note: String = "") {
        val existing = bookmarkDao.findByUrl(url)
        if (existing == null) {
            bookmarkDao.insert(
                BookmarkEntity(title = title.ifBlank { url }, url = url, platformName = platformName, note = note)
            )
        }
    }
    suspend fun toggleBookmark(title: String, url: String, platformName: String): Boolean {
        val existing = bookmarkDao.findByUrl(url)
        return if (existing != null) {
            bookmarkDao.deleteByUrl(url)
            false
        } else {
            bookmarkDao.insert(BookmarkEntity(title = title.ifBlank { url }, url = url, platformName = platformName))
            true
        }
    }
    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    // Playlists
    suspend fun createPlaylist(name: String, description: String): Long =
        playlistDao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    suspend fun renamePlaylist(playlist: PlaylistEntity, name: String, description: String) =
        playlistDao.updatePlaylist(playlist.copy(name = name.trim(), description = description.trim()))
    suspend fun deletePlaylist(id: Long) = playlistDao.deletePlaylist(id)
    suspend fun addItemToPlaylist(item: PlaylistItemEntity): Long = playlistDao.insertItem(item)
    suspend fun deletePlaylistItem(id: Long) = playlistDao.deleteItem(id)
    suspend fun getItemsForPlaylist(playlistId: Long): List<PlaylistItemEntity> =
        playlistDao.getItemsForPlaylist(playlistId)

    // Conversions
    suspend fun insertConversion(entity: ConversionEntity): Long = conversionDao.insert(entity)
    suspend fun deleteConversion(id: Long) = conversionDao.deleteById(id)

    // Settings
    suspend fun setDefaultVideoQuality(quality: VideoQuality) = settingsStore.setDefaultVideoQuality(quality)
    suspend fun setDefaultAudioFormat(format: AudioFormat) = settingsStore.setDefaultAudioFormat(format)
    suspend fun setDefaultThreeGpProfile(profile: ThreeGpProfile) = settingsStore.setDefaultThreeGpProfile(profile)
    suspend fun setMaxConcurrentDownloads(count: Int) = settingsStore.setMaxConcurrentDownloads(count)
    suspend fun setWifiOnly(enabled: Boolean) = settingsStore.setWifiOnly(enabled)
    suspend fun setAutoAnalyzeClipboard(enabled: Boolean) = settingsStore.setAutoAnalyzeClipboard(enabled)
    suspend fun setNotificationsEnabled(enabled: Boolean) = settingsStore.setNotificationsEnabled(enabled)
}
