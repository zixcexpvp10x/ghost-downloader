package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.FileActionsHelper
import com.example.ui.components.NeonPillBadge
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GhostBorder
import com.example.ui.theme.GhostSurface
import com.example.ui.theme.GhostSurfaceHigh
import com.example.ui.theme.GhostSurfaceHighest
import com.example.ui.theme.GhostTextMuted
import com.example.ui.theme.GhostTextPrimary
import com.example.ui.theme.GhostVoid
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.GhostViewModel

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    viewModel: GhostViewModel,
    onAnalyzeCurrentUrl: (String) -> Unit,
    onGoToDownloads: () -> Unit
) {
    val targetUrl by viewModel.browserUrl.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val sniffed by viewModel.sniffedMedia.collectAsStateWithLifecycle()

    var addressText by remember(targetUrl) { mutableStateOf(targetUrl) }
    var pageTitle by remember { mutableStateOf("Smart Browser") }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showSnifferSheet by remember { mutableStateOf(false) }

    val isBookmarked = remember(bookmarks, targetUrl) {
        bookmarks.any { it.url.equals(targetUrl, ignoreCase = true) }
    }

    LaunchedEffect(targetUrl) {
        val wv = webViewRef
        if (wv != null && wv.url != targetUrl && FileActionsHelper.isSafeHttpUrl(targetUrl)) {
            viewModel.clearSniffedMedia()
            wv.loadUrl(targetUrl)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                webChromeClient = null
                destroy()
            }
            webViewRef = null
        }
    }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    val quickPortals = remember {
        listOf(
            "Wikimedia" to "https://commons.wikimedia.org/wiki/Main_Page",
            "Archive.org" to "https://archive.org/details/movies",
            "SoundHelix" to "https://www.soundhelix.com/audio-examples",
            "YouTube" to "https://m.youtube.com",
            "Instagram" to "https://www.instagram.com",
            "TikTok" to "https://www.tiktok.com",
            "Facebook" to "https://m.facebook.com"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GhostVoid)
    ) {
        // Top Browser Bar
        Surface(color = GhostSurface, tonalElevation = 2.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browser_url_input"),
                        shape = RoundedCornerShape(14.dp),
                        placeholder = {
                            Text(stringResource(R.string.browser_url_hint), color = GhostTextMuted, maxLines = 1)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "HTTPS status",
                                tint = if (targetUrl.startsWith("https://", true)) NeonEmerald else GhostTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonViolet,
                            unfocusedBorderColor = GhostBorder,
                            focusedContainerColor = GhostVoid,
                            unfocusedContainerColor = GhostSurfaceHigh,
                            focusedTextColor = GhostTextPrimary,
                            unfocusedTextColor = GhostTextPrimary
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val normalized = FileActionsHelper.normalizeUserUrl(addressText)
                                viewModel.setBrowserUrl(normalized)
                                webViewRef?.loadUrl(normalized)
                            }
                        )
                    )
                    IconButton(
                        onClick = { onAnalyzeCurrentUrl(targetUrl) },
                        modifier = Modifier.testTag("browser_analyze_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_analyze_link),
                            tint = CyberCyan
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleBookmark(pageTitle, targetUrl, "Smart Browser") },
                        modifier = Modifier.testTag("browser_bookmark_btn")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_bookmark),
                            tint = if (isBookmarked) NeonPurpleBright else GhostTextMuted
                        )
                    }
                }

                // Quick Portal Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPortals.forEach { (label, url) ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.clearSniffedMedia()
                                    viewModel.setBrowserUrl(url)
                                    webViewRef?.loadUrl(url)
                                }
                                .testTag("browser_portal_${label.lowercase()}"),
                            color = GhostSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GhostBorder)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = GhostTextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = NeonViolet,
                trackColor = GhostSurfaceHigh
            )
        }

        // Main WebView Container with Sniffer Floating Pill
        Box(modifier = Modifier.weight(1f)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mediaPlaybackRequiresUserGesture = true
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }
                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) pageTitle = title
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val nextUrl = request?.url?.toString() ?: return true
                                return !nextUrl.startsWith("https://", true) && !nextUrl.startsWith("http://", true)
                            }
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                if (!url.isNullOrBlank()) {
                                    addressText = url
                                    viewModel.setBrowserUrl(url)
                                }
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }
                            override fun onPageFinished(view: WebView?, url: String?) {
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }
                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                                val reqUrl = request?.url?.toString()
                                if (!reqUrl.isNullOrBlank()) {
                                    viewModel.recordSniffedMedia(reqUrl, request.requestHeaders["Accept"])
                                }
                                return super.shouldInterceptRequest(view, request)
                            }
                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    progress = 100
                                    val msg = error?.description?.toString()?.takeIf { it.isNotBlank() } ?: "Page failed to load"
                                    viewModel.emitMessage(msg)
                                }
                            }
                            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    viewModel.emitMessage("Browser renderer restarted after an internal WebView error.")
                                }
                                view?.destroy()
                                webViewRef = null
                                return true
                            }
                        }
                        loadUrl(targetUrl)
                        webViewRef = this
                    }
                }
            )

            // Floating Media Sniffer Pill when real authorized media streams are detected
            if (sniffed.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .testTag("browser_sniffer_pill")
                        .clickable { showSnifferSheet = true },
                    color = NeonViolet,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = GhostVoid, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${sniffed.size} Media Detected",
                            style = MaterialTheme.typography.labelLarge,
                            color = GhostVoid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom Browser Controls Strip
        Surface(color = GhostSurface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                IconButton(
                    onClick = { webViewRef?.goBack() },
                    enabled = canGoBack,
                    modifier = Modifier.testTag("browser_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = if (canGoBack) GhostTextPrimary else GhostTextMuted
                    )
                }
                IconButton(
                    onClick = { webViewRef?.goForward() },
                    enabled = canGoForward,
                    modifier = Modifier.testTag("browser_forward_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.cd_forward),
                        tint = if (canGoForward) GhostTextPrimary else GhostTextMuted
                    )
                }
                IconButton(
                    onClick = { webViewRef?.reload() },
                    modifier = Modifier.testTag("browser_reload_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_reload),
                        tint = NeonLavender
                    )
                }
                IconButton(
                    onClick = { showSnifferSheet = true },
                    modifier = Modifier.testTag("browser_sniffer_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.browser_detected_media),
                        tint = if (sniffed.isNotEmpty()) CyberCyan else GhostTextMuted
                    )
                }
            }
        }
    }

    if (showSnifferSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSnifferSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = GhostSurfaceHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.browser_detected_media),
                        style = MaterialTheme.typography.titleLarge,
                        color = GhostTextPrimary
                    )
                    IconButton(onClick = { showSnifferSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = GhostTextMuted)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (sniffed.isEmpty()) {
                    Text(
                        text = "No authorized direct media streams detected on this page yet. Play an open-license video/audio file or tap Analyze to probe the page.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GhostTextMuted,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {
                        items(sniffed, key = { it.url }) { item ->
                            Surface(
                                color = GhostSurfaceHighest,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GhostBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GhostTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        NeonPillBadge(text = item.ext.uppercase(), accentColor = CyberCyan)
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.enqueueSniffedMedia(item)
                                            showSnifferSheet = false
                                            onGoToDownloads()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = GhostVoid),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
