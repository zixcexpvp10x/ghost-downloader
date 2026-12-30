package com.example.engine

import com.example.data.model.AnalyzedStream
import com.example.data.model.AuthorizationStatus
import com.example.data.model.LinkAnalysisResult
import com.example.data.model.MediaCategory
import com.example.data.model.PlatformType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.TimeUnit

class LinkAnalyzerService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun detectPlatform(url: String): PlatformType {
        val host = try {
            URI(url).host?.lowercase(Locale.ROOT) ?: ""
        } catch (_: Exception) {
            ""
        }
        val path = try {
            URI(url).path?.lowercase(Locale.ROOT) ?: ""
        } catch (_: Exception) {
            ""
        }

        // Always enforce restricted/DRM platform checks BEFORE file-extension checks.
        val restrictedPlatform = when {
            host == "youtu.be" || host.endsWith(".youtu.be") ||
                host.contains("youtube.com") || host.contains("youtube-nocookie.com") ||
                host.contains("googlevideo.com") -> PlatformType.YOUTUBE
            host.contains("facebook.com") || host.contains("fb.watch") ||
                host == "fb.com" || host.endsWith(".fb.com") || host.contains("fbcdn.net") -> PlatformType.FACEBOOK
            host.contains("instagram.com") || host.contains("cdninstagram.com") -> PlatformType.INSTAGRAM
            host.contains("tiktok.com") || host.contains("tiktokcdn") -> PlatformType.TIKTOK
            host.contains("vimeo.com") -> PlatformType.VIMEO
            host.contains("twitter.com") || host == "x.com" || host.endsWith(".x.com") -> PlatformType.X_TWITTER
            host.contains("soundcloud.com") -> PlatformType.SOUNDCLOUD
            else -> null
        }
        if (restrictedPlatform != null) return restrictedPlatform

        if (isDirectMediaExtension(path)) return PlatformType.DIRECT_MEDIA

        return when {
            host.contains("wikimedia.org") || host.contains("wikipedia.org") -> PlatformType.WIKIMEDIA
            host.contains("archive.org") -> PlatformType.INTERNET_ARCHIVE
            else -> PlatformType.OPEN_WEB
        }
    }

    private fun isDirectMediaExtension(path: String): Boolean {
        val ext = path.substringAfterLast('.', "")
        return ext in setOf("mp4", "webm", "mkv", "mov", "3gp", "mp3", "m4a", "aac", "ogg", "wav", "flac", "m3u8", "mpd")
    }

    fun extractFirstUrl(rawInput: String): String {
        val trimmed = rawInput.trim()
        val match = Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(trimmed)
        if (match != null) return match.value.trimEnd('.', ',', ')', ']', ';')
        return if (trimmed.isNotEmpty() && !trimmed.contains(' ') && trimmed.contains('.')) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    suspend fun analyze(rawInput: String): LinkAnalysisResult = withContext(Dispatchers.IO) {
        val normalized = extractFirstUrl(rawInput)

        if (!FileActionsHelper.isSafeHttpUrl(normalized)) {
            return@withContext LinkAnalysisResult(
                sourceUrl = rawInput.trim(),
                title = "Invalid URL",
                platform = PlatformType.OPEN_WEB,
                status = AuthorizationStatus.ERROR,
                message = "Please enter a valid http:// or https:// media URL."
            )
        }

        if (normalized.startsWith("http://", ignoreCase = true)) {
            return@withContext LinkAnalysisResult(
                sourceUrl = normalized,
                title = "HTTPS Required",
                platform = detectPlatform(normalized),
                status = AuthorizationStatus.ERROR,
                message = "For device security, Ghost Downloader enforces HTTPS connections. Try replacing http:// with https://."
            )
        }

        val platform = detectPlatform(normalized)

        // Respect DRM / Platform Terms strictly on closed portals (never redirect or fake-download).
        if (platform.isRestrictedPortal) {
            return@withContext LinkAnalysisResult(
                sourceUrl = normalized,
                title = "${platform.displayName} — Direct Download Restricted",
                platform = platform,
                status = AuthorizationStatus.RESTRICTED_PLATFORM,
                message = "Direct downloading from ${platform.displayName} is restricted due to platform Terms of Service and/or DRM protection. Ghost Downloader does not bypass DRM or use fake download links. Paste an authorized direct media URL (MP4/MP3/M4A/WebM/3GP), or use the optional Open in Browser button to view the page manually."
            )
        }

        // Perform real HTTP HEAD request first (safe fallback to Range GET).
        val headInfo = probeHeaders(normalized)
            ?: return@withContext LinkAnalysisResult(
                sourceUrl = normalized,
                title = extractReadableName(normalized),
                platform = platform,
                status = AuthorizationStatus.ERROR,
                message = "Could not reach server. Check your internet connection or verify the link is publicly accessible."
            )

        val finalUrl = headInfo.finalUrl
        val contentType = headInfo.contentType.lowercase(Locale.ROOT)
        val extFromUrl = finalUrl.substringBefore('?').substringBefore('#').substringAfterLast('.', "").lowercase(Locale.ROOT)

        // Detect DASH / Widevine DRM manifests honestly.
        if (contentType.contains("dash+xml") || extFromUrl == "mpd") {
            return@withContext LinkAnalysisResult(
                sourceUrl = finalUrl,
                title = headInfo.fileName ?: extractReadableName(finalUrl),
                platform = platform,
                status = AuthorizationStatus.DRM_PROTECTED,
                message = "MPEG-DASH manifest detected. Adaptive DRM-protected streams cannot be downloaded directly.",
                contentType = headInfo.contentType,
                contentLengthBytes = headInfo.contentLength
            )
        }

        // Parse real HLS (.m3u8) manifest if open and unencrypted.
        if (contentType.contains("mpegurl") || extFromUrl == "m3u8") {
            return@withContext parseHlsManifest(finalUrl, platform, headInfo.contentType)
        }

        // Direct authorized video/audio binary stream!
        if (contentType.startsWith("video/") || contentType.startsWith("audio/") || isDirectMediaExtension(finalUrl.substringBefore('?').lowercase(Locale.ROOT))) {
            val resolvedExt = resolveExtension(contentType, extFromUrl)
            val resolvedMime = if (contentType.startsWith("video/") || contentType.startsWith("audio/")) {
                contentType.substringBefore(';').trim()
            } else {
                FileActionsHelper.guessMimeType("file.$resolvedExt")
            }
            val category = FileActionsHelper.guessCategory(resolvedMime, resolvedExt)
            val title = (headInfo.fileName ?: extractReadableName(finalUrl)).substringBeforeLast('.')
            val stream = AnalyzedStream(
                url = finalUrl,
                label = "Native ${resolvedExt.uppercase(Locale.ROOT)} Stream",
                formatExt = resolvedExt,
                mimeType = resolvedMime,
                category = category,
                resolutionLabel = if (category == MediaCategory.AUDIO) "Source Audio" else "Native Source",
                sizeBytes = headInfo.contentLength,
                supportsResume = headInfo.supportsResume
            )
            return@withContext LinkAnalysisResult(
                sourceUrl = finalUrl,
                title = title,
                platform = if (platform == PlatformType.OPEN_WEB) PlatformType.DIRECT_MEDIA else platform,
                status = AuthorizationStatus.DIRECT_AUTHORIZED,
                message = buildString {
                    append("Direct authorized stream ready. ")
                    if (headInfo.supportsResume) append("Supports Pause/Resume (HTTP Range).")
                    else append("Server sends full stream without range resume.")
                },
                contentType = resolvedMime,
                contentLengthBytes = headInfo.contentLength,
                supportsResume = headInfo.supportsResume,
                streams = listOf(stream)
            )
        }

        // Otherwise, scan HTML page for open graph metadata & direct <video>/<audio>/<source> tags.
        if (contentType.contains("text/html") || contentType.isBlank()) {
            return@withContext scanHtmlForMedia(finalUrl, platform)
        }

        // Generic downloadable binary file (e.g., application/octet-stream)
        val ext = extFromUrl.ifBlank { "bin" }
        val stream = AnalyzedStream(
            url = finalUrl,
            label = "Direct File (${ext.uppercase(Locale.ROOT)})",
            formatExt = ext,
            mimeType = contentType.substringBefore(';').ifBlank { "application/octet-stream" },
            category = FileActionsHelper.guessCategory(contentType, ext),
            resolutionLabel = "Original",
            sizeBytes = headInfo.contentLength,
            supportsResume = headInfo.supportsResume
        )
        return@withContext LinkAnalysisResult(
            sourceUrl = finalUrl,
            title = headInfo.fileName ?: extractReadableName(finalUrl),
            platform = platform,
            status = AuthorizationStatus.DIRECT_AUTHORIZED,
            message = "Direct downloadable file detected (${headInfo.contentType.ifBlank { "binary" }}).",
            contentType = headInfo.contentType,
            contentLengthBytes = headInfo.contentLength,
            supportsResume = headInfo.supportsResume,
            streams = listOf(stream)
        )
    }

    private data class ProbeHeaderInfo(
        val finalUrl: String,
        val contentType: String,
        val contentLength: Long,
        val supportsResume: Boolean,
        val fileName: String?
    )

    private fun probeHeaders(url: String): ProbeHeaderInfo? {
        val headReq = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", "GhostDownloader/1.0 (Android)")
            .build()
        try {
            client.newCall(headReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    return extractProbeInfo(resp.request.url.toString(), resp.headers["Content-Type"], resp.headers["Content-Length"], resp.headers["Accept-Ranges"], resp.headers["Content-Disposition"])
                }
            }
        } catch (_: Exception) {
            // Fall through to GET range probe
        }

        val rangeReq = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", "GhostDownloader/1.0 (Android)")
            .header("Range", "bytes=0-0")
            .build()
        return try {
            client.newCall(rangeReq).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) return null
                val contentRange = resp.headers["Content-Range"]
                val totalFromRange = contentRange?.substringAfter('/')?.toLongOrNull() ?: -1L
                val contentLen = if (totalFromRange > 0L) totalFromRange else (resp.headers["Content-Length"]?.toLongOrNull() ?: -1L)
                val resumable = resp.code == 206 || resp.headers["Accept-Ranges"]?.contains("bytes", true) == true
                ProbeHeaderInfo(
                    finalUrl = resp.request.url.toString(),
                    contentType = resp.headers["Content-Type"] ?: "",
                    contentLength = contentLen,
                    supportsResume = resumable,
                    fileName = parseContentDispositionFilename(resp.headers["Content-Disposition"])
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractProbeInfo(
        finalUrl: String,
        contentType: String?,
        contentLengthHeader: String?,
        acceptRanges: String?,
        contentDisposition: String?
    ): ProbeHeaderInfo {
        return ProbeHeaderInfo(
            finalUrl = finalUrl,
            contentType = contentType ?: "",
            contentLength = contentLengthHeader?.toLongOrNull() ?: -1L,
            supportsResume = acceptRanges?.contains("bytes", true) == true,
            fileName = parseContentDispositionFilename(contentDisposition)
        )
    }

    private fun parseContentDispositionFilename(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val utf8Match = Regex("filename\\*=UTF-8''([^;]+)", RegexOption.IGNORE_CASE).find(header)
        if (utf8Match != null) {
            return try {
                URLDecoder.decode(utf8Match.groupValues[1].trim(), "UTF-8")
            } catch (_: Exception) {
                utf8Match.groupValues[1].trim()
            }
        }
        val basicMatch = Regex("filename=\"?([^\";]+)\"?", RegexOption.IGNORE_CASE).find(header)
        return basicMatch?.groupValues?.get(1)?.trim()
    }

    private fun parseHlsManifest(url: String, platform: PlatformType, contentType: String): LinkAnalysisResult {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", "GhostDownloader/1.0 (Android)")
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return LinkAnalysisResult(
                        sourceUrl = url,
                        title = extractReadableName(url),
                        platform = platform,
                        status = AuthorizationStatus.ERROR,
                        message = "Server returned HTTP ${resp.code} while reading playlist manifest."
                    )
                }
                val body = resp.body?.string()?.take(200_000) ?: ""
                val hasEncryptionKey = Regex("#EXT-X-KEY:.*METHOD=(?!NONE)[A-Z0-9-]+", RegexOption.IGNORE_CASE).containsMatchIn(body)
                if (hasEncryptionKey || body.contains("SAMPLE-AES", true) || body.contains("WIDEVINE", true)) {
                    return LinkAnalysisResult(
                        sourceUrl = url,
                        title = extractReadableName(url),
                        platform = platform,
                        status = AuthorizationStatus.DRM_PROTECTED,
                        message = "Encrypted / DRM-protected HLS stream detected. Ghost Downloader does not bypass encryption or DRM.",
                        contentType = contentType
                    )
                }
                val lines = body.lines()
                val variants = mutableListOf<AnalyzedStream>()
                for (i in lines.indices) {
                    val line = lines[i].trim()
                    if (line.startsWith("#EXT-X-STREAM-INF:")) {
                        val res = Regex("RESOLUTION=(\\d+x\\d+)").find(line)?.groupValues?.get(1) ?: "Adaptive"
                        val bw = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
                        val height = res.substringAfter('x', "").toIntOrNull()
                        val qualityTag = when {
                            height == null -> res
                            height >= 2160 -> "$res (4K)"
                            height >= 1440 -> "$res (2K)"
                            height >= 1080 -> "$res (1080p)"
                            height >= 720 -> "$res (720p)"
                            height >= 480 -> "$res (480p)"
                            height >= 360 -> "$res (360p)"
                            else -> "$res (${height}p)"
                        }
                        val bwLabel = if (bw > 0L) " • ${bw / 1000} kbps" else ""
                        val nextUrlLine = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }?.trim()
                        if (nextUrlLine != null) {
                            val resolved = try {
                                URI(url).resolve(nextUrlLine).toString()
                            } catch (_: Exception) {
                                nextUrlLine
                            }
                            variants.add(
                                AnalyzedStream(
                                    url = resolved,
                                    label = "HLS $qualityTag$bwLabel",
                                    formatExt = "m3u8",
                                    mimeType = "application/vnd.apple.mpegurl",
                                    category = MediaCategory.VIDEO,
                                    resolutionLabel = qualityTag,
                                    bitrateBps = bw,
                                    isHlsManifest = true
                                )
                            )
                        }
                    }
                }
                LinkAnalysisResult(
                    sourceUrl = url,
                    title = extractReadableName(url),
                    platform = platform,
                    status = AuthorizationStatus.HLS_MANIFEST_OPEN,
                    message = if (variants.isNotEmpty()) {
                        "Found ${variants.size} unencrypted HLS stream variant(s). Note: HLS playlists save as .m3u8 manifest; direct MP4 URLs are recommended for offline playback."
                    } else {
                        "Open HLS manifest detected. Bookmark or open in Smart Browser for playback."
                    },
                    contentType = contentType,
                    streams = variants
                )
            }
        } catch (e: Exception) {
            LinkAnalysisResult(
                sourceUrl = url,
                title = extractReadableName(url),
                platform = platform,
                status = AuthorizationStatus.ERROR,
                message = e.localizedMessage ?: "Failed to inspect HLS manifest."
            )
        }
    }

    private fun scanHtmlForMedia(url: String, platform: PlatformType): LinkAnalysisResult {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) GhostDownloader/1.0")
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return LinkAnalysisResult(
                        sourceUrl = url,
                        title = extractReadableName(url),
                        platform = platform,
                        status = AuthorizationStatus.ERROR,
                        message = "Page returned HTTP ${resp.code}."
                    )
                }
                val html = readLimitedString(resp.body?.byteStream(), 512 * 1024)
                val title = extractMeta(html, "og:title")
                    ?: Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                        .find(html)?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")?.trim()
                    ?: extractReadableName(url)
                val thumb = extractMeta(html, "og:image")?.let { resolveRelative(url, it) }

                val foundUrls = linkedSetOf<String>()
                listOf("og:video", "og:video:url", "og:video:secure_url", "og:audio").forEach { prop ->
                    extractMeta(html, prop)?.let { foundUrls.add(resolveRelative(url, it)) }
                }

                val srcRegex = Regex(
                    """(?:src|href)\s*=\s*["']([^"']+\.(?:mp4|webm|m4a|mp3|ogg|wav|3gp)(?:\?[^"']*)?)["']""",
                    RegexOption.IGNORE_CASE
                )
                srcRegex.findAll(html).forEach { m ->
                    foundUrls.add(resolveRelative(url, m.groupValues[1]))
                }

                val streams = foundUrls
                    .filter { it.startsWith("https://", true) && !detectPlatform(it).isRestrictedPortal }
                    .take(12)
                    .mapIndexed { idx, mediaUrl ->
                        val ext = mediaUrl.substringBefore('?').substringAfterLast('.', "mp4").lowercase(Locale.ROOT)
                        val probe = if (idx < 6) probeHeaders(mediaUrl) else null
                        val finalMediaUrl = probe?.finalUrl ?: mediaUrl
                        val mime = probe?.contentType?.substringBefore(';')?.trim()?.takeIf { it.startsWith("video/") || it.startsWith("audio/") }
                            ?: FileActionsHelper.guessMimeType("file.$ext")
                        val category = FileActionsHelper.guessCategory(mime, ext)
                        AnalyzedStream(
                            url = finalMediaUrl,
                            label = (probe?.fileName ?: extractReadableName(finalMediaUrl)),
                            formatExt = ext,
                            mimeType = mime,
                            category = category,
                            resolutionLabel = if (category == MediaCategory.AUDIO) "Source Audio" else "Direct Web Source",
                            sizeBytes = probe?.contentLength ?: -1L,
                            supportsResume = probe?.supportsResume ?: false
                        )
                    }

                if (streams.isNotEmpty()) {
                    LinkAnalysisResult(
                        sourceUrl = url,
                        title = title,
                        platform = platform,
                        status = AuthorizationStatus.HTML_SOURCES_FOUND,
                        message = "Found ${streams.size} direct authorized media source(s) on this page.",
                        thumbnailUrl = thumb,
                        contentType = "text/html",
                        streams = streams
                    )
                } else {
                    LinkAnalysisResult(
                        sourceUrl = url,
                        title = title,
                        platform = platform,
                        status = AuthorizationStatus.RESTRICTED_PLATFORM,
                        message = "No direct unencrypted media file URL was exposed in the static HTML. Open this page in the Smart Browser to browse authorized media sources or bookmark it.",
                        thumbnailUrl = thumb,
                        contentType = "text/html"
                    )
                }
            }
        } catch (e: Exception) {
            LinkAnalysisResult(
                sourceUrl = url,
                title = extractReadableName(url),
                platform = platform,
                status = AuthorizationStatus.ERROR,
                message = e.localizedMessage ?: "Failed to analyze web page."
            )
        }
    }

    private fun readLimitedString(stream: java.io.InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        return stream.use { input ->
            val buf = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (total < maxBytes) {
                val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
                if (read <= 0) break
                out.write(buf, 0, read)
                total += read
            }
            out.toString("UTF-8")
        }
    }

    private fun extractMeta(html: String, propertyName: String): String? {
        val pattern = Regex(
            """<meta[^>]+(?:property|name)\s*=\s*["']${Regex.escape(propertyName)}["'][^>]+content\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        return pattern.find(html)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun resolveRelative(base: String, target: String): String {
        return try {
            URI(base).resolve(target.replace("&amp;", "&")).toString()
        } catch (_: Exception) {
            target
        }
    }

    private fun resolveExtension(contentType: String, extFromUrl: String): String {
        if (extFromUrl in setOf("mp4", "webm", "mkv", "mov", "3gp", "mp3", "m4a", "aac", "ogg", "wav", "flac")) {
            return extFromUrl
        }
        return when {
            contentType.contains("video/mp4") -> "mp4"
            contentType.contains("video/webm") -> "webm"
            contentType.contains("video/3gpp") -> "3gp"
            contentType.contains("audio/mpeg") -> "mp3"
            contentType.contains("audio/mp4") || contentType.contains("audio/x-m4a") -> "m4a"
            contentType.contains("audio/aac") -> "aac"
            contentType.contains("audio/ogg") -> "ogg"
            contentType.contains("audio/wav") -> "wav"
            else -> extFromUrl.ifBlank { "mp4" }
        }
    }

    private fun extractReadableName(url: String): String {
        return try {
            val seg = URI(url).path?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: URI(url).host ?: "media"
            URLDecoder.decode(seg, "UTF-8")
        } catch (_: Exception) {
            url.substringAfterLast('/').substringBefore('?').ifBlank { "media" }
        }
    }
}
