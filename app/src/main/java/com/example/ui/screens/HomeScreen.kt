package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnalyzedStream
import com.example.data.model.AudioFormat
import com.example.data.model.AuthorizationStatus
import com.example.data.model.DownloadStatus
import com.example.data.model.LinkAnalysisResult
import com.example.data.model.MediaCategory
import com.example.data.model.OpenMediaCatalog
import com.example.data.model.OpenMediaPreset
import com.example.data.model.ThreeGpProfile
import com.example.data.model.VideoQuality
import com.example.engine.FileActionsHelper
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.CompliancePolicyDialog
import com.example.ui.components.GhostLogoMark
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
import com.example.ui.viewmodel.AnalysisUiState
import com.example.ui.viewmodel.GhostViewModel

@Composable
fun HomeScreen(
    viewModel: GhostViewModel,
    onOpenBrowser: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpen3gpStudio: () -> Unit
) {
    val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val selectedQuality by viewModel.selectedVideoQuality.collectAsStateWithLifecycle()
    val selectedAudio by viewModel.selectedAudioFormat.collectAsStateWithLifecycle()
    val selected3gp by viewModel.selected3gpProfile.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    var showPolicyDialog by remember { mutableStateOf(false) }
    var formatMode by remember { mutableStateOf(MediaCategory.VIDEO) } // VIDEO, AUDIO, THREE_GP
    var pendingPlaylistItem by remember { mutableStateOf<Pair<String, Triple<String, String, MediaCategory>>?>(null) }

    val activeDownloads = remember(downloads) {
        downloads.filter {
            val st = DownloadStatus.entries.firstOrNull { s -> s.name == it.status }
            st == DownloadStatus.DOWNLOADING || st == DownloadStatus.QUEUED
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GhostVoid),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top branded hero banner
            item {
                HeroHeaderBanner(
                    activeCount = activeDownloads.size,
                    onPolicyClick = { showPolicyDialog = true },
                    onActiveClick = onOpenDownloads
                )
            }

            // URL Paste & Live Analyzer
            item {
                UrlAnalyzerCard(
                    urlInput = urlInput,
                    onUrlChange = viewModel::setUrlInput,
                    onPasteClick = viewModel::pasteFromClipboard,
                    onAnalyzeClick = { viewModel.analyzeUrl() },
                    onClearClick = viewModel::clearAnalysis,
                    isAnalyzing = analysisState is AnalysisUiState.Analyzing
                )
            }

            // Analysis Result Panel (animated reveal)
            item {
                AnimatedVisibility(
                    visible = analysisState is AnalysisUiState.Result,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val result = (analysisState as? AnalysisUiState.Result)?.data
                    if (result != null) {
                        AnalysisResultCard(
                            result = result,
                            selectedQuality = selectedQuality,
                            selected3gp = selected3gp,
                            activeFormatMode = formatMode,
                            onDownloadStream = { stream, auto3gp, autoM4a ->
                                viewModel.enqueueStream(
                                    stream = stream,
                                    title = result.title,
                                    platformName = result.platform.displayName,
                                    qualityLabel = when {
                                        auto3gp != null -> auto3gp.shortLabel
                                        autoM4a -> "M4A Audio"
                                        stream.category == MediaCategory.AUDIO -> "${stream.formatExt.uppercase()} • ${stream.resolutionLabel}"
                                        stream.isHlsManifest -> stream.resolutionLabel
                                        else -> "${stream.resolutionLabel} • ${stream.formatExt.uppercase()}"
                                    },
                                    autoConvert3gp = auto3gp,
                                    autoExtractM4a = autoM4a
                                )
                                onOpenDownloads()
                            },
                            onOpenInBrowser = { onOpenBrowser(result.sourceUrl) },
                            onBookmark = {
                                viewModel.toggleBookmark(result.title, result.sourceUrl, result.platform.displayName)
                            },
                            onAddToPlaylist = { stream ->
                                pendingPlaylistItem = result.title to Triple(stream.url, stream.formatExt, stream.category)
                            }
                        )
                    }
                }
            }

            // Active Downloads Mini-Strip
            if (activeDownloads.isNotEmpty()) {
                item {
                    val top = activeDownloads.first()
                    val progress = if (top.totalBytes > 0L) {
                        (top.downloadedBytes.toFloat() / top.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    GlassNeonCard(
                        glowAccent = true,
                        borderColor = CyberCyan.copy(alpha = 0.55f),
                        contentPadding = 14.dp,
                        modifier = Modifier
                            .testTag("home_active_mini_card")
                            .clickable(onClick = onOpenDownloads)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(CyberCyan.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = CyberCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${activeDownloads.size} active • ${top.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = GhostTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${FileActionsHelper.formatBytes(top.downloadedBytes)} / ${FileActionsHelper.formatBytes(top.totalBytes)} • ${FileActionsHelper.formatSpeed(top.speedBytesPerSec)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberCyan
                                    )
                                }
                            }
                            TextButton(onClick = onOpenDownloads) {
                                Text("Queue", color = CyberCyan)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = CyberCyan,
                            trackColor = GhostSurfaceHighest
                        )
                    }
                }
            }

            // Format & Quality Selector Hub (Video 240p-4K, Audio MP3/M4A, 3GP Button Phone)
            item {
                SectionHeaderRow(
                    title = "Format & Quality Studio",
                    subtitle = "Choose target preset for Video, Audio, or legacy 3GP",
                    trailing = {
                        TextButton(
                            onClick = onOpen3gpStudio,
                            modifier = Modifier.testTag("home_open_3gp_studio")
                        ) {
                            Text("3GP Studio", color = NeonPurpleBright)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonSelectChip(
                        label = "Video",
                        subLabel = "240p–4K",
                        selected = formatMode == MediaCategory.VIDEO,
                        onClick = { formatMode = MediaCategory.VIDEO },
                        modifier = Modifier.weight(1f),
                        accent = NeonViolet,
                        testTag = "mode_video_chip"
                    )
                    NeonSelectChip(
                        label = "Audio",
                        subLabel = "MP3 / M4A",
                        selected = formatMode == MediaCategory.AUDIO,
                        onClick = { formatMode = MediaCategory.AUDIO },
                        modifier = Modifier.weight(1f),
                        accent = CyberCyan,
                        testTag = "mode_audio_chip"
                    )
                    NeonSelectChip(
                        label = "3GP",
                        subLabel = "Button Phone",
                        selected = formatMode == MediaCategory.THREE_GP,
                        onClick = { formatMode = MediaCategory.THREE_GP },
                        modifier = Modifier.weight(1f),
                        accent = NeonAmber,
                        testTag = "mode_3gp_chip"
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                when (formatMode) {
                    MediaCategory.VIDEO -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VideoQuality.entries.forEach { q ->
                                NeonSelectChip(
                                    label = q.shortLabel,
                                    subLabel = q.note.substringBefore(' '),
                                    selected = selectedQuality == q,
                                    onClick = { viewModel.selectVideoQuality(q) },
                                    accent = NeonViolet,
                                    testTag = "quality_${q.shortLabel.lowercase()}"
                                )
                            }
                        }
                    }
                    MediaCategory.AUDIO -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AudioFormat.entries.forEach { fmt ->
                                NeonSelectChip(
                                    label = fmt.label,
                                    subLabel = fmt.note,
                                    selected = selectedAudio == fmt,
                                    onClick = { viewModel.selectAudioFormat(fmt) },
                                    accent = CyberCyan,
                                    modifier = Modifier.weight(1f),
                                    testTag = "audio_${fmt.ext}"
                                )
                            }
                        }
                    }
                    MediaCategory.THREE_GP, MediaCategory.OTHER -> {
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
                                    selected = selected3gp == profile,
                                    onClick = { viewModel.select3gpProfile(profile) },
                                    accent = NeonAmber,
                                    testTag = "threegp_${profile.name.lowercase()}"
                                )
                            }
                        }
                    }
                }
            }

            // Platform Access Grid
            item {
                SectionHeaderRow(
                    title = stringResource(R.string.home_authorized_sources),
                    subtitle = "Tap any platform to check access inside the app"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OpenMediaCatalog.supportedPlatforms.forEach { info ->
                        val accent = if (info.directDownloadable) NeonEmerald else NeonPurpleBright
                        Surface(
                            modifier = Modifier
                                .width(142.dp)
                                .testTag("platform_card_${info.name.lowercase().replace(" ", "_")}")
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (info.url.isNotBlank()) {
                                        viewModel.analyzeUrl(info.url)
                                    } else {
                                        viewModel.pasteFromClipboard()
                                    }
                                },
                            color = GhostSurfaceHigh,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = if (info.directDownloadable) Icons.Rounded.Public else Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    NeonPillBadge(
                                        text = if (info.directDownloadable) "OPEN" else "WEB",
                                        accentColor = accent
                                    )
                                }
                                Text(
                                    text = info.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GhostTextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = info.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GhostTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Quick Open-License Media (100% real downloadable files!)
            item {
                SectionHeaderRow(
                    title = stringResource(R.string.home_quick_media),
                    subtitle = "Real HTTPS open-license MP4 & MP3 downloads"
                )
            }

            items(OpenMediaCatalog.presets, key = { it.id }) { preset ->
                OpenMediaPresetCard(
                    preset = preset,
                    onDownload = {
                        viewModel.enqueuePreset(
                            preset = preset,
                            autoConvert3gp = if (formatMode == MediaCategory.THREE_GP && preset.category == MediaCategory.VIDEO) selected3gp else null,
                            autoExtractM4a = formatMode == MediaCategory.AUDIO && preset.category == MediaCategory.VIDEO
                        )
                        onOpenDownloads()
                    },
                    onAnalyze = { viewModel.analyzeUrl(preset.url) },
                    onAddToPlaylist = {
                        val ext = preset.formatLabel.lowercase()
                        pendingPlaylistItem = preset.title to Triple(preset.url, ext, preset.category)
                    }
                )
            }

            // Subtle honest compliance footer
            item {
                NoticeBanner(
                    text = stringResource(R.string.home_compliance_note),
                    modifier = Modifier.clickable { showPolicyDialog = true }
                )
            }
        }
    }

    if (showPolicyDialog) {
        CompliancePolicyDialog(onDismiss = { showPolicyDialog = false })
    }

    val pending = pendingPlaylistItem
    if (pending != null) {
        val (title, triple) = pending
        val (url, ext, cat) = triple
        val mime = FileActionsHelper.guessMimeType("file.$ext")
        AddToPlaylistDialog(
            itemTitle = title,
            playlists = playlists,
            onSelectPlaylist = { pl ->
                viewModel.addItemToPlaylist(pl.id, title, url, ext, if (cat == MediaCategory.AUDIO) "Audio" else selectedQuality.shortLabel, cat, mime)
                pendingPlaylistItem = null
            },
            onCreateAndAdd = { name ->
                viewModel.createPlaylistAndAddItem(name, title, url, ext, if (cat == MediaCategory.AUDIO) "Audio" else selectedQuality.shortLabel, cat, mime)
                pendingPlaylistItem = null
            },
            onDismiss = { pendingPlaylistItem = null }
        )
    }
}

@Composable
private fun HeroHeaderBanner(
    activeCount: Int,
    onPolicyClick: () -> Unit,
    onActiveClick: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ghost_hero_banner)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(NeonViolet.copy(alpha = 0.7f), CyberCyan.copy(alpha = 0.35f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        AsyncImage(
            model = R.drawable.img_ghost_hero_banner,
            contentDescription = null,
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
                        listOf(
                            GhostVoid.copy(alpha = 0.90f),
                            GhostVoid.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GhostLogoMark(size = 46.dp)
                    Column {
                        Text(
                            text = "GHOST",
                            style = MaterialTheme.typography.headlineMedium,
                            color = GhostTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "DOWNLOADER",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonPurpleBright
                        )
                    }
                }
                IconButton(
                    onClick = onPolicyClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GhostSurfaceHigh.copy(alpha = 0.7f))
                        .testTag("home_policy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Terms and DRM policy",
                        tint = NeonEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonPillBadge(text = "240p → 4K", accentColor = NeonViolet)
                NeonPillBadge(text = "MP3 / M4A", accentColor = CyberCyan)
                NeonPillBadge(text = "3GP", accentColor = NeonAmber)
                if (activeCount > 0) {
                    NeonPillBadge(
                        text = "$activeCount LIVE",
                        accentColor = NeonEmerald,
                        modifier = Modifier.clickable(onClick = onActiveClick)
                    )
                }
            }
        }
    }
}

@Composable
private fun UrlAnalyzerCard(
    urlInput: String,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onAnalyzeClick: () -> Unit,
    onClearClick: () -> Unit,
    isAnalyzing: Boolean
) {
    GlassNeonCard(glowAccent = true, contentPadding = 14.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = NeonPurpleBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "URL Paste & Link Analyzer",
                style = MaterialTheme.typography.titleSmall,
                color = GhostTextPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = urlInput,
            onValueChange = onUrlChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.home_paste_hint),
                    color = GhostTextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("url_input_field"),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonViolet,
                unfocusedBorderColor = GhostBorder,
                focusedContainerColor = GhostVoid.copy(alpha = 0.7f),
                unfocusedContainerColor = GhostVoid.copy(alpha = 0.5f),
                focusedTextColor = GhostTextPrimary,
                unfocusedTextColor = GhostTextPrimary,
                cursorColor = CyberCyan
            ),
            trailingIcon = {
                if (urlInput.isNotEmpty()) {
                    IconButton(
                        onClick = onClearClick,
                        modifier = Modifier.testTag("url_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.home_clear_action),
                            tint = GhostTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { onAnalyzeClick() })
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onPasteClick,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("paste_url_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.home_paste_action))
            }
            Button(
                onClick = onAnalyzeClick,
                enabled = !isAnalyzing,
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .testTag("analyze_url_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonViolet,
                    contentColor = GhostVoid
                )
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = GhostVoid
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scanning…", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.home_analyze_action), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AnalysisResultCard(
    result: LinkAnalysisResult,
    selectedQuality: VideoQuality,
    selected3gp: ThreeGpProfile,
    activeFormatMode: MediaCategory,
    onDownloadStream: (AnalyzedStream, ThreeGpProfile?, Boolean) -> Unit,
    onOpenInBrowser: () -> Unit,
    onBookmark: () -> Unit,
    onAddToPlaylist: (AnalyzedStream) -> Unit
) {
    val (accent, statusIcon, badgeText) = when (result.status) {
        AuthorizationStatus.DIRECT_AUTHORIZED -> Triple(NeonEmerald, Icons.Rounded.CheckCircle, "AUTHORIZED DIRECT")
        AuthorizationStatus.HLS_MANIFEST_OPEN -> Triple(CyberCyan, Icons.Rounded.GraphicEq, "OPEN HLS")
        AuthorizationStatus.HTML_SOURCES_FOUND -> Triple(NeonEmerald, Icons.Rounded.CheckCircle, "${result.streams.size} SOURCES FOUND")
        AuthorizationStatus.RESTRICTED_PLATFORM -> Triple(NeonAmber, Icons.Rounded.WarningAmber, "RESTRICTED / TOS")
        AuthorizationStatus.DRM_PROTECTED -> Triple(NeonRose, Icons.Rounded.Shield, "DRM PROTECTED")
        AuthorizationStatus.ERROR -> Triple(NeonRose, Icons.Rounded.ErrorOutline, "PROBE ERROR")
    }

    GlassNeonCard(
        glowAccent = true,
        borderColor = accent.copy(alpha = 0.5f),
        contentPadding = 14.dp,
        modifier = Modifier.testTag("analysis_result_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NeonPillBadge(text = badgeText, accentColor = accent, icon = statusIcon)
            NeonPillBadge(text = result.platform.displayName, accentColor = NeonPurpleBright)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = result.title,
            style = MaterialTheme.typography.titleMedium,
            color = GhostTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = result.message,
            style = MaterialTheme.typography.bodySmall,
            color = GhostTextSecondary
        )
        if (result.contentLengthBytes > 0L) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "File Size: ${FileActionsHelper.formatBytes(result.contentLengthBytes)} • ${result.contentType.ifBlank { "media" }}" +
                    if (result.supportsResume) " • Resumable" else "",
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan
            )
        } else if (result.contentType.isNotBlank() && result.streams.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Format: ${result.contentType} • Size not reported by server",
                style = MaterialTheme.typography.labelSmall,
                color = GhostTextMuted
            )
        }

        if (result.streams.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            result.streams.forEach { stream ->
                Surface(
                    color = GhostSurfaceHighest,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GhostBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stream.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GhostTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(stream.formatExt.uppercase())
                                        append(" • ")
                                        append(stream.resolutionLabel)
                                        if (stream.bitrateBps > 0L && !stream.label.contains("kbps")) {
                                            append(" • ${stream.bitrateBps / 1000} kbps")
                                        }
                                        if (stream.sizeBytes > 0L) {
                                            append(" • ${FileActionsHelper.formatBytes(stream.sizeBytes)}")
                                        }
                                        if (stream.supportsResume) {
                                            append(" • Resume")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GhostTextMuted
                                )
                            }
                            IconButton(
                                onClick = { onAddToPlaylist(stream) },
                                modifier = Modifier.testTag("analysis_add_playlist")
                            ) {
                                Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = NeonLavender)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onDownloadStream(
                                        stream,
                                        if (activeFormatMode == MediaCategory.THREE_GP && stream.category == MediaCategory.VIDEO) selected3gp else null,
                                        false
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("analysis_download_primary"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = GhostVoid)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (stream.category == MediaCategory.VIDEO) {
                                        if (activeFormatMode == MediaCategory.THREE_GP) "Save + 3GP" else "Download ${stream.formatExt.uppercase()}"
                                    } else {
                                        "Download ${stream.formatExt.uppercase()}"
                                    },
                                    maxLines = 1
                                )
                            }
                            if (stream.category == MediaCategory.VIDEO && stream.formatExt == "mp4") {
                                OutlinedButton(
                                    onClick = { onDownloadStream(stream, null, true) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("analysis_download_m4a"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CyberCyan)
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("M4A", color = CyberCyan)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenInBrowser,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("analysis_open_browser"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GhostBorder)
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = NeonLavender, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open in Browser", color = GhostTextPrimary, maxLines = 1)
            }
            OutlinedButton(
                onClick = onBookmark,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("analysis_bookmark_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GhostBorder)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = NeonLavender, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bookmark", color = GhostTextPrimary)
            }
        }
    }
}

@Composable
private fun OpenMediaPresetCard(
    preset: OpenMediaPreset,
    onDownload: () -> Unit,
    onAnalyze: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    val accent = if (preset.category == MediaCategory.AUDIO) CyberCyan else NeonViolet
    GlassNeonCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (preset.category == MediaCategory.AUDIO) Icons.Rounded.AudioFile else Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = GhostTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${preset.creator} • ${preset.formatLabel} • ${preset.qualityLabel} • ${preset.approxSizeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GhostTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onAddToPlaylist,
                modifier = Modifier.testTag("preset_playlist_${preset.id}")
            ) {
                Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = NeonLavender)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onAnalyze,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("preset_analyze_${preset.id}"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, GhostBorder)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = GhostTextSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Inspect", color = GhostTextSecondary)
            }
            Button(
                onClick = onDownload,
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp)
                    .testTag("preset_download_${preset.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = GhostVoid)
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download", fontWeight = FontWeight.Bold)
            }
        }
    }
}
