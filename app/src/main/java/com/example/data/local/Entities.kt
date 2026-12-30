package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceUrl: String,
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val formatExt: String,
    val category: String, // VIDEO, AUDIO, THREE_GP, OTHER
    val qualityLabel: String,
    val platformName: String,
    val status: String, // QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val supportsResume: Boolean = false,
    val errorMessage: String? = null,
    val postConvert3gpProfile: String? = null,
    val postExtractM4a: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val platformName: String,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val title: String,
    val sourceUrl: String,
    val formatExt: String,
    val qualityLabel: String,
    val category: String,
    val mimeType: String,
    val localFilePath: String? = null,
    val position: Int = 0,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversions")
data class ConversionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceTitle: String,
    val outputFileName: String,
    val outputPath: String,
    val formatLabel: String, // e.g. "3GP 144p", "M4A Audio"
    val mimeType: String,
    val sizeBytes: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)
