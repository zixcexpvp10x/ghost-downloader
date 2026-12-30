package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AudioFormat
import com.example.data.model.ThreeGpProfile
import com.example.data.model.VideoQuality
import com.example.engine.FileActionsHelper
import com.example.ui.components.CompliancePolicyDialog
import com.example.ui.components.GhostLogoMark
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.NeonPillBadge
import com.example.ui.components.NeonSelectChip
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GhostBorder
import com.example.ui.theme.GhostSurfaceHighest
import com.example.ui.theme.GhostTextMuted
import com.example.ui.theme.GhostTextPrimary
import com.example.ui.theme.GhostTextSecondary
import com.example.ui.theme.GhostVoid
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.GhostViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: GhostViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val storage by viewModel.storageStats.collectAsStateWithLifecycle()
    var showPolicyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshStorageStats()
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GhostLogoMark(size = 44.dp)
                    Column {
                        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, color = GhostTextPrimary)
                        Text("Ghost Downloader v1.0 • Black & Purple Neon", style = MaterialTheme.typography.labelSmall, color = NeonPurpleBright)
                    }
                }
            }

            // Media Defaults
            item {
                SectionHeaderRow(title = stringResource(R.string.settings_defaults), subtitle = "Persisted locally via DataStore")
                Spacer(modifier = Modifier.height(8.dp))
                GlassNeonCard(contentPadding = 14.dp) {
                    Text("Default Video Quality", style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoQuality.entries.forEach { q ->
                            NeonSelectChip(
                                label = q.shortLabel,
                                selected = settings.defaultVideoQuality == q,
                                onClick = { viewModel.updateDefaultVideoQuality(q) },
                                accent = NeonViolet,
                                testTag = "settings_vq_${q.shortLabel.lowercase()}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Default Audio Format", style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AudioFormat.entries.forEach { fmt ->
                            NeonSelectChip(
                                label = fmt.label,
                                selected = settings.defaultAudioFormat == fmt,
                                onClick = { viewModel.updateDefaultAudioFormat(fmt) },
                                accent = CyberCyan,
                                modifier = Modifier.weight(1f),
                                testTag = "settings_audio_${fmt.ext}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Default 3GP Button-Phone Profile", style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThreeGpProfile.entries.forEach { p ->
                            NeonSelectChip(
                                label = p.shortLabel,
                                subLabel = p.label,
                                selected = settings.defaultThreeGpProfile == p,
                                onClick = { viewModel.updateDefaultThreeGpProfile(p) },
                                accent = NeonAmber,
                                testTag = "settings_3gp_${p.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            // Engine Preferences
            item {
                SectionHeaderRow(title = stringResource(R.string.settings_engine))
                Spacer(modifier = Modifier.height(8.dp))
                GlassNeonCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = NeonPurpleBright)
                            Column {
                                Text("Simultaneous Downloads", style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary)
                                Text("Queue slot limit for batch tasks", style = MaterialTheme.typography.bodySmall, color = GhostTextMuted)
                            }
                        }
                        NeonPillBadge(text = "${settings.maxConcurrentDownloads} MAX", accentColor = NeonViolet)
                    }
                    Slider(
                        value = settings.maxConcurrentDownloads.toFloat(),
                        onValueChange = { viewModel.updateMaxConcurrent(it.roundToInt()) },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonViolet,
                            activeTrackColor = NeonViolet,
                            inactiveTrackColor = GhostSurfaceHighest
                        ),
                        modifier = Modifier.testTag("settings_concurrent_slider")
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        title = "Download on Wi-Fi Only",
                        subtitle = "Automatically pauses queue on cellular data",
                        checked = settings.wifiOnly,
                        onCheckedChange = viewModel::updateWifiOnly,
                        testTag = "settings_wifi_only"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingSwitchRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Auto-Analyze Pasted Links",
                        subtitle = "Off by default. Analyzes inside the app (never opens Browser).",
                        checked = settings.autoAnalyzeClipboard,
                        onCheckedChange = viewModel::updateAutoAnalyzeClipboard,
                        testTag = "settings_auto_analyze"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingSwitchRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Completion Notifications",
                        subtitle = "Alert when downloads finish",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = viewModel::updateNotificationsEnabled,
                        testTag = "settings_notifications"
                    )
                }
            }

            // Storage & Cleanup
            item {
                SectionHeaderRow(title = stringResource(R.string.settings_storage))
                Spacer(modifier = Modifier.height(8.dp))
                GlassNeonCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = CyberCyan)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Scoped Media Storage", style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary)
                            Text(
                                text = storage.rootPath.ifBlank { "App external Downloads/GhostDownloader" },
                                style = MaterialTheme.typography.labelSmall,
                                color = GhostTextMuted
                            )
                        }
                        NeonPillBadge(text = FileActionsHelper.formatBytes(storage.totalBytes), accentColor = CyberCyan)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StorageStatTile("Video", FileActionsHelper.formatBytes(storage.videoBytes), NeonViolet, Modifier.weight(1f))
                        StorageStatTile("Audio", FileActionsHelper.formatBytes(storage.audioBytes), CyberCyan, Modifier.weight(1f))
                        StorageStatTile("3GP", FileActionsHelper.formatBytes(storage.threeGpBytes), NeonAmber, Modifier.weight(1f))
                        StorageStatTile("Cache", FileActionsHelper.formatBytes(storage.cacheBytes), NeonPurpleBright, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = viewModel::clearTempCache,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_clear_cache"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Cache")
                        }
                        OutlinedButton(
                            onClick = viewModel::clearCompletedHistory,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_clear_history"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = NeonRose, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear History", color = NeonRose)
                        }
                    }
                }
            }

            // Compliance & Info
            item {
                GlassNeonCard(
                    glowAccent = false,
                    borderColor = NeonEmerald.copy(alpha = 0.45f),
                    contentPadding = 14.dp,
                    modifier = Modifier
                        .testTag("settings_policy_card")
                        .clickable { showPolicyDialog = true }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(26.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_compliance), style = MaterialTheme.typography.titleMedium, color = GhostTextPrimary)
                            Text("View DRM, copyright, and real-streaming policy", style = MaterialTheme.typography.bodySmall, color = GhostTextMuted)
                        }
                        NeonPillBadge(text = "VIEW", accentColor = NeonEmerald)
                    }
                }
            }
        }
    }

    if (showPolicyDialog) {
        CompliancePolicyDialog(onDismiss = { showPolicyDialog = false })
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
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
            Icon(icon, contentDescription = null, tint = GhostTextSecondary, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = GhostTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GhostTextMuted)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = GhostVoid,
                checkedTrackColor = NeonViolet,
                uncheckedThumbColor = GhostTextMuted,
                uncheckedTrackColor = GhostSurfaceHighest
            )
        )
    }
}

@Composable
private fun StorageStatTile(
    label: String,
    sizeText: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(GhostSurfaceHighest, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        Spacer(modifier = Modifier.height(2.dp))
        Text(sizeText, style = MaterialTheme.typography.labelSmall, color = GhostTextPrimary, maxLines = 1)
    }
}
