package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaCategory
import com.example.data.model.ThreeGpProfile
import com.example.engine.FileActionsHelper
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.NeonPillBadge
import com.example.ui.components.NeonSelectChip
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GhostBorder
import com.example.ui.theme.GhostSurface
import com.example.ui.theme.GhostSurfaceHighest
import com.example.ui.theme.GhostTextMuted
import com.example.ui.theme.GhostTextPrimary
import com.example.ui.theme.GhostTextSecondary
import com.example.ui.theme.GhostVoid
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.GhostViewModel

@Composable
fun DownloadsScreen(
    viewModel: GhostViewModel,
    onGoHome: () -> Unit,
    onGoTo3gpStudio: () -> Unit
) {
    val context = LocalContext.current
    val allDownloads by viewModel.downloads.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedDownloadsTab.collectAsStateWithLifecycle()
    val selected3gp by viewModel.selected3gpProfile.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    var historyFilter by remember { mutableStateOf<MediaCategory?>(null) }
    var playlistTarget by remember { mutableStateOf<DownloadEntity?>(null) }

    val activeItems = remember(allDownloads) {
        allDownloads.filter {
            it.status != DownloadStatus.COMPLETED.name
        }
    }
    val completedItems = remember(allDownloads, historyFilter) {
        allDownloads.filter { it.status == DownloadStatus.COMPLETED.name }
            .filter { historyFilter == null || it.category == historyFilter?.name }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GhostVoid),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Download Manager",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GhostTextPrimary
                )
                Text(
                    text = "${activeItems.count { it.status == DownloadStatus.DOWNLOADING.name }} active • ${allDownloads.count { it.status == DownloadStatus.COMPLETED.name }} completed",
                    style = MaterialTheme.typography.labelSmall,
                    color = GhostTextMuted
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = GhostSurface,
                contentColor = NeonPurpleBright,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = NeonViolet,
                        height = 3.dp
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { viewModel.setDownloadsTab(0) },
                    modifier = Modifier.testTag("downloads_tab_active"),
                    text = {
                        Text("${stringResource(R.string.downloads_tab_active)} (${activeItems.size})")
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.setDownloadsTab(1) },
                    modifier = Modifier.testTag("downloads_tab_history"),
                    text = {
                        Text("${stringResource(R.string.downloads_tab_history)} (${allDownloads.count { it.status == DownloadStatus.COMPLETED.name }})")
                    }
                )
            }

            if (selectedTab == 0) {
                // Batch Queue Controls
                if (activeItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = viewModel::pauseAll,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("queue_pause_all"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pause All", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = viewModel::resumeAll,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("queue_resume_all"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Resume All", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = viewModel::clearFailedAndCancelled,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("queue_clear_failed"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GhostBorder)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear failed", tint = NeonRose, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (activeItems.isEmpty()) {
                    EmptyVaultState(
                        title = "Queue is Empty",
                        message = stringResource(R.string.downloads_empty_active),
                        actionLabel = "Go to Home",
                        onAction = onGoHome
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeItems, key = { it.id }) { item ->
                            ActiveDownloadCard(
                                item = item,
                                onPause = { viewModel.pauseDownload(item.id) },
                                onResume = { viewModel.resumeDownload(item.id) },
                                onCancel = { viewModel.cancelDownload(item.id) },
                                onDelete = { viewModel.deleteDownloadAndFile(item) }
                            )
                        }
                    }
                }
            } else {
                // History Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonSelectChip(
                        label = "All",
                        selected = historyFilter == null,
                        onClick = { historyFilter = null },
                        accent = NeonViolet,
                        testTag = "history_filter_all"
                    )
                    NeonSelectChip(
                        label = "Video",
                        selected = historyFilter == MediaCategory.VIDEO,
                        onClick = { historyFilter = MediaCategory.VIDEO },
                        accent = NeonViolet,
                        testTag = "history_filter_video"
                    )
                    NeonSelectChip(
                        label = "Audio",
                        selected = historyFilter == MediaCategory.AUDIO,
                        onClick = { historyFilter = MediaCategory.AUDIO },
                        accent = CyberCyan,
                        testTag = "history_filter_audio"
                    )
                    NeonSelectChip(
                        label = "3GP",
                        selected = historyFilter == MediaCategory.THREE_GP,
                        onClick = { historyFilter = MediaCategory.THREE_GP },
                        accent = NeonAmber,
                        testTag = "history_filter_3gp"
                    )
                }

                if (completedItems.isEmpty()) {
                    EmptyVaultState(
                        title = "No History Yet",
                        message = stringResource(R.string.downloads_empty_history),
                        actionLabel = "Browse Open Media",
                        onAction = onGoHome
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(completedItems, key = { it.id }) { item ->
                            CompletedDownloadCard(
                                item = item,
                                selected3gp = selected3gp,
                                onOpen = {
                                    val ok = FileActionsHelper.openFile(context, item.filePath, item.mimeType)
                                    if (!ok) viewModel.emitMessage("No app available or file missing.")
                                },
                                onShare = {
                                    val ok = FileActionsHelper.shareFile(context, item.filePath, item.mimeType)
                                    if (!ok) viewModel.emitMessage("Could not share file.")
                                },
                                onExport = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        val ok = FileActionsHelper.exportToPublicDownloads(context, item.filePath, item.mimeType)
                                        viewModel.emitMessage(
                                            if (ok) "Saved copy to Downloads/GhostDownloader" else "Export failed."
                                        )
                                    } else {
                                        viewModel.emitMessage("Saved in app Downloads folder.")
                                    }
                                },
                                onConvert3gp = {
                                    viewModel.convertLocalFileTo3gp(item.filePath, item.title, selected3gp)
                                    onGoTo3gpStudio()
                                },
                                onExtractM4a = {
                                    viewModel.extractAudioFromLocalFile(item.filePath, item.title)
                                    onGoTo3gpStudio()
                                },
                                onAddToPlaylist = { playlistTarget = item },
                                onDelete = { viewModel.deleteDownloadAndFile(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    val target = playlistTarget
    if (target != null) {
        val cat = MediaCategory.entries.firstOrNull { it.name == target.category } ?: MediaCategory.VIDEO
        AddToPlaylistDialog(
            itemTitle = target.title,
            playlists = playlists,
            onSelectPlaylist = { pl ->
                viewModel.addItemToPlaylist(pl.id, target.title, target.sourceUrl, target.formatExt, target.qualityLabel, cat, target.mimeType, target.filePath)
                playlistTarget = null
            },
            onCreateAndAdd = { name ->
                viewModel.createPlaylistAndAddItem(name, target.title, target.sourceUrl, target.formatExt, target.qualityLabel, cat, target.mimeType, target.filePath)
                playlistTarget = null
            },
            onDismiss = { playlistTarget = null }
        )
    }
}

@Composable
private fun ActiveDownloadCard(
    item: DownloadEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val status = DownloadStatus.entries.firstOrNull { it.name == item.status } ?: DownloadStatus.QUEUED
    val accent = when (status) {
        DownloadStatus.DOWNLOADING -> CyberCyan
        DownloadStatus.QUEUED -> NeonViolet
        DownloadStatus.PAUSED -> NeonAmber
        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> NeonRose
        DownloadStatus.COMPLETED -> NeonEmerald
    }
    val progress = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val pctText = if (item.totalBytes > 0L) "${(progress * 100).toInt()}%" else "…"
    val remaining = if (item.totalBytes > item.downloadedBytes) item.totalBytes - item.downloadedBytes else -1L

    GlassNeonCard(glowAccent = status == DownloadStatus.DOWNLOADING, borderColor = accent.copy(alpha = 0.45f), contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = GhostTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    NeonPillBadge(text = status.label.uppercase(), accentColor = accent)
                    NeonPillBadge(text = item.qualityLabel, accentColor = NeonPurpleBright)
                }
            }
            Text(
                text = pctText,
                style = MaterialTheme.typography.titleLarge,
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (status == DownloadStatus.DOWNLOADING && item.totalBytes <= 0L) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = GhostSurfaceHighest
            )
        } else {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = GhostSurfaceHighest
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${FileActionsHelper.formatBytes(item.downloadedBytes)} / ${FileActionsHelper.formatBytes(item.totalBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = GhostTextSecondary
            )
            Text(
                text = if (status == DownloadStatus.DOWNLOADING) {
                    "${FileActionsHelper.formatSpeed(item.speedBytesPerSec)} • ETA ${FileActionsHelper.formatEta(remaining, item.speedBytesPerSec)}"
                } else {
                    if (item.supportsResume) "Range resume ready" else item.platformName
                },
                style = MaterialTheme.typography.labelSmall,
                color = GhostTextMuted
            )
        }
        if (!item.errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = NeonRose, modifier = Modifier.size(14.dp))
                Text(item.errorMessage, style = MaterialTheme.typography.bodySmall, color = NeonRose, maxLines = 2)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (status) {
                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                    OutlinedButton(
                        onClick = onPause,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dl_pause_${item.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonAmber)
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.cd_pause), tint = NeonAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pause", color = NeonAmber)
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dl_cancel_${item.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonRose)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_cancel), tint = NeonRose, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancel", color = NeonRose)
                    }
                }
                DownloadStatus.PAUSED, DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                    FilledTonalButton(
                        onClick = onResume,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dl_resume_${item.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = NeonViolet.copy(alpha = 0.2f), contentColor = NeonLavender)
                    ) {
                        Icon(
                            imageVector = if (status == DownloadStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_resume),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (status == DownloadStatus.PAUSED) "Resume" else "Retry")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dl_delete_${item.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GhostBorder)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = NeonRose, modifier = Modifier.size(18.dp))
                    }
                }
                DownloadStatus.COMPLETED -> Unit
            }
        }
    }
}

@Composable
private fun CompletedDownloadCard(
    item: DownloadEntity,
    selected3gp: ThreeGpProfile,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onConvert3gp: () -> Unit,
    onExtractM4a: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit
) {
    val isVideo = item.category == MediaCategory.VIDEO.name
    val accent = when (item.category) {
        MediaCategory.AUDIO.name -> CyberCyan
        MediaCategory.THREE_GP.name -> NeonAmber
        else -> NeonEmerald
    }
    GlassNeonCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (item.category) {
                    MediaCategory.AUDIO.name -> Icons.Rounded.AudioFile
                    MediaCategory.THREE_GP.name -> Icons.Rounded.PhoneAndroid
                    else -> Icons.Rounded.VideoFile
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = GhostTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.formatExt.uppercase()} • ${item.qualityLabel} • ${FileActionsHelper.formatBytes(item.downloadedBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GhostTextMuted
                )
            }
            NeonPillBadge(text = "DONE", accentColor = NeonEmerald, icon = Icons.Rounded.DownloadDone)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onOpen,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("hist_open_${item.id}"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Open")
            }
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GhostBorder)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.cd_share), tint = NeonLavender, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share", color = GhostTextPrimary)
            }
            if (isVideo) {
                OutlinedButton(
                    onClick = onConvert3gp,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(selected3gp.shortLabel, color = NeonAmber)
                }
                OutlinedButton(
                    onClick = onExtractM4a,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("M4A", color = CyberCyan)
                }
            }
            IconButton(onClick = onExport) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = "Export to public Downloads", tint = GhostTextSecondary)
            }
            IconButton(onClick = onAddToPlaylist) {
                Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = NeonLavender)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = NeonRose)
            }
        }
    }
}
