package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DownloadStatus
import com.example.ui.components.GhostLogoMark
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GhostDownloaderTheme
import com.example.ui.theme.GhostObsidian
import com.example.ui.theme.GhostSurface
import com.example.ui.theme.GhostSurfaceHighest
import com.example.ui.theme.GhostTextMuted
import com.example.ui.theme.GhostTextPrimary
import com.example.ui.theme.GhostVoid
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.GhostViewModel

private enum class GhostDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BROWSER("browser", R.string.nav_browser, Icons.Rounded.Language, Icons.Outlined.Language, "nav_browser"),
    DOWNLOADS("downloads", R.string.nav_downloads, Icons.Rounded.Download, Icons.Outlined.Download, "nav_downloads"),
    LIBRARY("library", R.string.nav_library, Icons.Rounded.Folder, Icons.Outlined.Folder, "nav_library"),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {

    private val viewModel: GhostViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        handleIncomingShareIntent(intent)

        setContent {
            GhostDownloaderTheme {
                GhostDownloaderAppShell(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            val urlMatch = Regex("https?://\\S+").find(sharedText)?.value
            if (!urlMatch.isNullOrBlank()) {
                viewModel.analyzeUrl(urlMatch)
            }
        }
    }
}

@Composable
private fun GhostDownloaderAppShell(viewModel: GhostViewModel) {
    val context = LocalContext.current
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDest by rememberSaveable { mutableStateOf(GhostDestination.HOME) }

    val activeBadgeCount = remember(downloads) {
        downloads.count {
            it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name
        }
    }

    // Android 13+ notification permission flow
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully; downloads still succeed without notifications */ }

    LaunchedEffect(activeBadgeCount) {
        if (activeBadgeCount > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = currentDest != GhostDestination.HOME) {
        currentDest = GhostDestination.HOME
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GhostVoid)
    ) {
        val useNavRail = maxWidth >= 600.dp

        val navigateToBrowser: (String) -> Unit = { url ->
            viewModel.clearSniffedMedia()
            viewModel.setBrowserUrl(url)
            currentDest = GhostDestination.BROWSER
        }
        val navigateToAnalyzer: (String) -> Unit = { url ->
            viewModel.analyzeUrl(url)
            currentDest = GhostDestination.HOME
        }
        val navigateToDownloads: () -> Unit = {
            currentDest = GhostDestination.DOWNLOADS
        }
        val navigateTo3gpStudio: () -> Unit = {
            viewModel.setLibraryTab(2)
            currentDest = GhostDestination.LIBRARY
        }

        if (useNavRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    containerColor = GhostObsidian,
                    contentColor = NeonLavender,
                    header = {
                        Box(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)) {
                            GhostLogoMark(size = 40.dp)
                        }
                    }
                ) {
                    GhostDestination.entries.forEach { dest ->
                        val selected = currentDest == dest
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentDest = dest },
                            modifier = Modifier.testTag(dest.testTag),
                            icon = {
                                NavIconWithBadge(
                                    dest = dest,
                                    selected = selected,
                                    activeCount = activeBadgeCount
                                )
                            },
                            label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = NeonLavender,
                                selectedTextColor = GhostTextPrimary,
                                unselectedIconColor = GhostTextMuted,
                                unselectedTextColor = GhostTextMuted,
                                indicatorColor = NeonViolet.copy(alpha = 0.25f)
                            )
                        )
                    }
                }
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = GhostVoid,
                    snackbarHost = { GhostSnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        DestinationHost(
                            currentDest = currentDest,
                            viewModel = viewModel,
                            onOpenBrowser = navigateToBrowser,
                            onAnalyzeUrl = navigateToAnalyzer,
                            onOpenDownloads = navigateToDownloads,
                            onOpen3gpStudio = navigateTo3gpStudio,
                            onGoHome = { currentDest = GhostDestination.HOME }
                        )
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = GhostVoid,
                snackbarHost = { GhostSnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = GhostObsidian,
                        tonalElevation = 0.dp
                    ) {
                        GhostDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                modifier = Modifier.testTag(dest.testTag),
                                icon = {
                                    NavIconWithBadge(
                                        dest = dest,
                                        selected = selected,
                                        activeCount = activeBadgeCount
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonLavender,
                                    selectedTextColor = GhostTextPrimary,
                                    unselectedIconColor = GhostTextMuted,
                                    unselectedTextColor = GhostTextMuted,
                                    indicatorColor = NeonViolet.copy(alpha = 0.24f)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    DestinationHost(
                        currentDest = currentDest,
                        viewModel = viewModel,
                        onOpenBrowser = navigateToBrowser,
                        onAnalyzeUrl = navigateToAnalyzer,
                        onOpenDownloads = navigateToDownloads,
                        onOpen3gpStudio = navigateTo3gpStudio,
                        onGoHome = { currentDest = GhostDestination.HOME }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    dest: GhostDestination,
    selected: Boolean,
    activeCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == GhostDestination.DOWNLOADS && activeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = CyberCyan,
                    contentColor = GhostVoid
                ) {
                    Text(activeCount.coerceAtMost(99).toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
    }
}

@Composable
private fun GhostSnackbarHost(hostState: SnackbarHostState) {
    SnackbarHost(hostState = hostState) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = GhostSurfaceHighest,
            contentColor = GhostTextPrimary,
            actionColor = CyberCyan
        )
    }
}

@Composable
private fun DestinationHost(
    currentDest: GhostDestination,
    viewModel: GhostViewModel,
    onOpenBrowser: (String) -> Unit,
    onAnalyzeUrl: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpen3gpStudio: () -> Unit,
    onGoHome: () -> Unit
) {
    when (currentDest) {
        GhostDestination.HOME -> HomeScreen(
            viewModel = viewModel,
            onOpenBrowser = onOpenBrowser,
            onOpenDownloads = onOpenDownloads,
            onOpen3gpStudio = onOpen3gpStudio
        )
        GhostDestination.BROWSER -> BrowserScreen(
            viewModel = viewModel,
            onAnalyzeCurrentUrl = onAnalyzeUrl,
            onGoToDownloads = onOpenDownloads
        )
        GhostDestination.DOWNLOADS -> DownloadsScreen(
            viewModel = viewModel,
            onGoHome = onGoHome,
            onGoTo3gpStudio = onOpen3gpStudio
        )
        GhostDestination.LIBRARY -> LibraryScreen(
            viewModel = viewModel,
            onOpenBrowser = onOpenBrowser,
            onAnalyzeUrl = onAnalyzeUrl,
            onGoToDownloads = onOpenDownloads
        )
        GhostDestination.SETTINGS -> SettingsScreen(viewModel = viewModel)
    }
}
