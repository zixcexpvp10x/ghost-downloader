package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.ConversionEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.MediaCategory
import com.example.data.model.ThreeGpProfile
import com.example.engine.FileActionsHelper
import com.example.ui.components.EmptyVaultState
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.NeonPillBadge
import com.example.ui.components.NeonSelectChip
import com.example.ui.components.NoticeBanner
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GhostBorder
import com.example.ui.theme.GhostSurface
import com.example.ui.theme.GhostSurfaceHigh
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
fun LibraryScreen(
    viewModel: GhostViewModel,
    onOpenBrowser: (String) -> Unit,
    onAnalyzeUrl: (String) -> Unit,
    onGoToDownloads: () -> Unit
) {
    val selectedTab by viewModel.selectedLibraryTab.collectAsStateWithLifecycle()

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
                    text = "Library & Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GhostTextPrimary
                )
                Text(
                    text = "Playlists • Bookmarks • 3GP & M4A Converter",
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
                    onClick = { viewModel.setLibraryTab(0) },
                    modifier = Modifier.testTag("library_tab_playlists"),
                    text = { Text(stringResource(R.string.library_tab_playlists), maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { viewModel.setLibraryTab(1) },
                    modifier = Modifier.testTag("library_tab_bookmarks"),
                    text = { Text(stringResource(R.string.library_tab_bookmarks), maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { viewModel.setLibraryTab(2) },
                    modifier = Modifier.testTag("library_tab_converter"),
                    text = { Text(stringResource(R.string.library_tab_converter), maxLines = 1) }
                )
            }

            when (selectedTab) {
                0 -> PlaylistsTab(viewModel = viewModel, onGoToDownloads = onGoToDownloads, onAnalyzeUrl = onAnalyzeUrl)
                1 -> BookmarksTab(viewModel = viewModel, onOpenBrowser = onOpenBrowser, onAnalyzeUrl = onAnalyzeUrl)
                else -> ThreeGpStudioTab(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun PlaylistsTab(
    viewModel: GhostViewModel,
    onGoToDownloads: () -> Unit,
    onAnalyzeUrl: (String) -> Unit
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val allItems by viewModel.playlistItems.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Your Playlists",
                subtitle = "${playlists.size} collection(s) • Batch download enabled",
                trailing = {
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("playlist_new_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = GhostVoid)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            )
        }

        if (playlists.isEmpty()) {
            item {
                EmptyVaultState(
                    title = "No Playlists Yet",
                    message = "Group authorized videos and audio streams to batch-download them in one tap.",
                    actionLabel = "Create Playlist",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(playlists, key = { it.id }) { pl ->
                val itemsForPl = allItems.filter { it.playlistId == pl.id }
                PlaylistCard(
                    playlist = pl,
                    items = itemsForPl,
                    onBatchDownload = {
                        viewModel.batchDownloadPlaylist(pl)
                        onGoToDownloads()
                    },
                    onDeletePlaylist = { viewModel.deletePlaylist(pl.id) },
                    onRemoveItem = viewModel::removePlaylistItem,
                    onInspectItem = { onAnalyzeUrl(it.sourceUrl) }
                )
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = GhostSurfaceHigh,
            title = { Text("Create Playlist", color = GhostTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createPlaylist(name, desc)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = GhostVoid)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = GhostTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: PlaylistEntity,
    items: List<PlaylistItemEntity>,
    onBatchDownload: () -> Unit,
    onDeletePlaylist: () -> Unit,
    onRemoveItem: (Long) -> Unit,
    onInspectItem: (PlaylistItemEntity) -> Unit
) {
    GlassNeonCard(glowAccent = true, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = NeonPurpleBright, modifier = Modifier.size(24.dp))
                Column {
                    Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = GhostTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${items.size} item(s)" + if (playlist.description.isNotBlank()) " • ${playlist.description}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = GhostTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDeletePlaylist) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = NeonRose)
            }
        }
        if (items.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            items.forEach { item ->
                Surface(
                    color = GhostSurfaceHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.formatExt.uppercase()} • ${item.qualityLabel}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                        }
                        IconButton(onClick = { onInspectItem(item) }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Inspect item", tint = GhostTextSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRemoveItem(item.id) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove from playlist", tint = GhostTextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onBatchDownload,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("playlist_batch_${playlist.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = GhostVoid)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("${stringResource(R.string.playlist_download_all)} (${items.size})", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BookmarksTab(
    viewModel: GhostViewModel,
    onOpenBrowser: (String) -> Unit,
    onAnalyzeUrl: (String) -> Unit
) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeaderRow(
                title = "Saved Bookmarks",
                subtitle = "${bookmarks.size} authorized site(s) & links",
                trailing = {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("bookmark_add_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = GhostVoid)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            )
        }

        if (bookmarks.isEmpty()) {
            item {
                EmptyVaultState(
                    title = "No Bookmarks Saved",
                    message = "Bookmark open media sites from the Smart Browser or add custom URLs here.",
                    actionLabel = "Add Bookmark",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            items(bookmarks, key = { it.id }) { bm ->
                BookmarkCard(
                    bookmark = bm,
                    onOpen = { onOpenBrowser(bm.url) },
                    onAnalyze = { onAnalyzeUrl(bm.url) },
                    onDelete = { viewModel.deleteBookmark(bm.id) }
                )
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = GhostSurfaceHigh,
            title = { Text("Add Bookmark", color = GhostTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addBookmark(title, url, "Saved Link", note)
                        showAddDialog = false
                    },
                    enabled = url.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = GhostVoid)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel", color = GhostTextSecondary) }
            }
        )
    }
}

@Composable
private fun BookmarkCard(
    bookmark: BookmarkEntity,
    onOpen: () -> Unit,
    onAnalyze: () -> Unit,
    onDelete: () -> Unit
) {
    GlassNeonCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(bookmark.title, style = MaterialTheme.typography.titleMedium, color = GhostTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(bookmark.url, style = MaterialTheme.typography.labelSmall, color = NeonLavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (bookmark.note.isNotBlank()) {
                    Text(bookmark.note, style = MaterialTheme.typography.bodySmall, color = GhostTextMuted, maxLines = 1)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark", tint = NeonRose)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(onClick = onOpen, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open")
            }
            OutlinedButton(onClick = onAnalyze, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GhostBorder)) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = GhostTextSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Analyze", color = GhostTextPrimary)
            }
        }
    }
}

@Composable
private fun ThreeGpStudioTab(viewModel: GhostViewModel) {
    val context = LocalContext.current
    val selectedProfile by viewModel.selected3gpProfile.collectAsStateWithLifecycle()
    val conversionState by viewModel.conversionState.collectAsStateWithLifecycle()
    val conversions by viewModel.conversions.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    val completedVideos = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.COMPLETED.name && it.category == MediaCategory.VIDEO.name }
    }

    val pickVideoFor3gp = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.convertPickedUriTo3gp(uri, selectedProfile)
        }
    }

    val pickVideoForM4a = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.extractPickedUriToM4a(uri)
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_converter_retro)
    } else null

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, NeonAmber.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_converter_retro,
                    contentDescription = "3GP Studio artwork",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(GhostVoid.copy(alpha = 0.92f), GhostVoid.copy(alpha = 0.4f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    NeonPillBadge(text = "OLD BUTTON PHONES", accentColor = NeonAmber, icon = Icons.Rounded.PhoneAndroid)
                    Column {
                        Text("3GP & Audio Studio", style = MaterialTheme.typography.headlineMedium, color = GhostTextPrimary)
                        Text(
                            "Real on-device MediaMuxer • Zero cloud uploads",
                            style = MaterialTheme.typography.bodySmall,
                            color = GhostTextSecondary
                        )
                    }
                }
            }
        }

        // Active / Recent Conversion Progress Banner
        item {
            AnimatedVisibility(visible = conversionState.isRunning || conversionState.statusMessage.isNotBlank() || conversionState.lastError != null) {
                val accent = when {
                    conversionState.lastError != null -> NeonRose
                    conversionState.isRunning -> CyberCyan
                    else -> NeonEmerald
                }
                GlassNeonCard(glowAccent = true, borderColor = accent.copy(alpha = 0.55f), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = conversionState.sourceName.ifBlank { "Conversion Engine" },
                                style = MaterialTheme.typography.titleSmall,
                                color = GhostTextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = conversionState.lastError ?: conversionState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = accent
                            )
                        }
                        if (conversionState.isRunning) {
                            IconButton(onClick = viewModel::cancelConversion) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel conversion", tint = NeonRose)
                            }
                        } else {
                            IconButton(onClick = viewModel::dismissConversionBanner) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = GhostTextMuted)
                            }
                        }
                    }
                    if (conversionState.isRunning) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { conversionState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = accent,
                            trackColor = GhostSurfaceHighest
                        )
                    }
                }
            }
        }

        // 3GP Profile Selector
        item {
            GlassNeonCard(contentPadding = 14.dp) {
                Text("Select Legacy 3GP Profile", style = MaterialTheme.typography.titleMedium, color = GhostTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Remuxes compatible H.264/MPEG-4/H.263 & AAC/AMR tracks directly into a real .3gp container.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GhostTextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThreeGpProfile.entries.forEach { profile ->
                        NeonSelectChip(
                            label = profile.shortLabel,
                            subLabel = profile.label,
                            selected = selectedProfile == profile,
                            onClick = { viewModel.select3gpProfile(profile) },
                            accent = NeonAmber,
                            testTag = "studio_profile_${profile.name.lowercase()}"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { pickVideoFor3gp.launch(arrayOf("video/*")) },
                        enabled = !conversionState.isRunning,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_pick_3gp"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = GhostVoid)
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick → 3GP", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { pickVideoForM4a.launch(arrayOf("video/*")) },
                        enabled = !conversionState.isRunning,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("studio_pick_m4a"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = GhostVoid)
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick → M4A", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Convert already-downloaded videos with one tap
        if (completedVideos.isNotEmpty()) {
            item {
                SectionHeaderRow(
                    title = "Convert Downloaded Videos",
                    subtitle = "Ready for 3GP packaging or lossless M4A extraction"
                )
            }
            items(completedVideos, key = { "src_${it.id}" }) { video ->
                GlassNeonCard(contentPadding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.title, style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(FileActionsHelper.formatBytes(video.downloadedBytes), style = MaterialTheme.typography.labelSmall, color = GhostTextMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { viewModel.convertLocalFileTo3gp(video.filePath, video.title, selectedProfile) },
                            enabled = !conversionState.isRunning,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("→ ${selectedProfile.shortLabel}")
                        }
                        OutlinedButton(
                            onClick = { viewModel.extractAudioFromLocalFile(video.filePath, video.title) },
                            enabled = !conversionState.isRunning,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyberCyan)
                        ) {
                            Text("→ M4A Audio", color = CyberCyan)
                        }
                    }
                }
            }
        }

        // Converted Outputs History
        item {
            SectionHeaderRow(
                title = "Studio Outputs",
                subtitle = "${conversions.size} converted file(s) saved locally"
            )
        }

        if (conversions.isEmpty()) {
            item {
                NoticeBanner(text = stringResource(R.string.converter_note_honest))
            }
        } else {
            items(conversions, key = { it.id }) { out ->
                ConversionOutputCard(
                    item = out,
                    onOpen = {
                        if (!FileActionsHelper.openFile(context, out.outputPath, out.mimeType)) {
                            viewModel.emitMessage("File missing or no compatible player.")
                        }
                    },
                    onShare = {
                        if (!FileActionsHelper.shareFile(context, out.outputPath, out.mimeType)) {
                            viewModel.emitMessage("Could not share file.")
                        }
                    },
                    onDelete = { viewModel.deleteConversion(out) }
                )
            }
        }
    }
}

@Composable
private fun ConversionOutputCard(
    item: ConversionEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val is3gp = item.mimeType == "video/3gpp"
    val accent = if (is3gp) NeonAmber else CyberCyan
    GlassNeonCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                imageVector = if (is3gp) Icons.Rounded.PhoneAndroid else Icons.Rounded.AudioFile,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(item.outputFileName, style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${item.formatLabel} • ${FileActionsHelper.formatBytes(item.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = GhostTextMuted)
            }
            NeonPillBadge(text = if (is3gp) "3GP" else "M4A", accentColor = accent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(onClick = onOpen, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play")
            }
            OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GhostBorder)) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = NeonLavender, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", color = GhostTextPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete output", tint = NeonRose)
            }
        }
    }
}
