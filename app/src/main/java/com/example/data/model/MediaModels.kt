package com.example.data.model

enum class MediaCategory(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    THREE_GP("3GP"),
    OTHER("File")
}

enum class VideoQuality(val label: String, val shortLabel: String, val heightPx: Int, val note: String) {
    P240("240p Low", "240p", 240, "Light data saver"),
    P360("360p Standard", "360p", 360, "Balanced mobile"),
    P480("480p SD", "480p", 480, "Clear small screen"),
    P720("720p HD", "720p", 720, "Crisp HD playback"),
    P1080("1080p Full HD", "1080p", 1080, "Sharp high detail"),
    P1440("1440p 2K", "2K", 1440, "Ultra clarity"),
    P2160("2160p 4K", "4K", 2160, "Maximum master quality");

    companion object {
        fun fromLabel(value: String): VideoQuality =
            entries.firstOrNull { it.shortLabel.equals(value, ignoreCase = true) || it.name == value } ?: P720
    }
}

enum class AudioFormat(val label: String, val ext: String, val mimeType: String, val note: String) {
    MP3("MP3 Audio", "mp3", "audio/mpeg", "Direct MP3 streams"),
    M4A("M4A / AAC", "m4a", "audio/mp4", "High efficiency & local extraction");

    companion object {
        fun fromExt(value: String): AudioFormat =
            entries.firstOrNull { it.ext.equals(value, ignoreCase = true) || it.name == value } ?: M4A
    }
}

enum class ThreeGpProfile(
    val label: String,
    val shortLabel: String,
    val width: Int,
    val height: Int,
    val frameRate: Int,
    val videoBitrate: Int,
    val audioBitrate: Int,
    val description: String
) {
    QCIF_144P(
        label = "QCIF 176×144",
        shortLabel = "144p 3GP",
        width = 176,
        height = 144,
        frameRate = 15,
        videoBitrate = 128_000,
        audioBitrate = 12_200,
        description = "Classic button phones (tiny file size)"
    ),
    QVGA_240P(
        label = "QVGA 320×240",
        shortLabel = "240p 3GP",
        width = 320,
        height = 240,
        frameRate = 20,
        videoBitrate = 256_000,
        audioBitrate = 24_000,
        description = "Wide feature phones (smooth playback)"
    ),
    CIF_288P(
        label = "CIF 352×288",
        shortLabel = "288p 3GP",
        width = 352,
        height = 288,
        frameRate = 24,
        videoBitrate = 384_000,
        audioBitrate = 32_000,
        description = "Enhanced 3GP legacy devices"
    );

    companion object {
        fun fromName(name: String): ThreeGpProfile =
            entries.firstOrNull { it.name == name || it.shortLabel == name } ?: QCIF_144P
    }
}

enum class PlatformType(
    val displayName: String,
    val accessPolicy: String,
    val isRestrictedPortal: Boolean
) {
    DIRECT_MEDIA("Direct Media", "Direct download permitted when authorized", false),
    OPEN_WEB("Open Web", "Scans authorized HTML5 video/audio sources", false),
    WIKIMEDIA("Wikimedia Commons", "Open Creative Commons media supported", false),
    INTERNET_ARCHIVE("Internet Archive", "Public domain & open archive streams", false),
    YOUTUBE("YouTube", "DRM/ToS restricted — browser & bookmark only", true),
    FACEBOOK("Facebook", "Auth/ToS restricted — authorized direct links only", true),
    INSTAGRAM("Instagram", "Auth/ToS restricted — authorized direct links only", true),
    TIKTOK("TikTok", "ToS restricted — authorized direct links only", true),
    VIMEO("Vimeo", "Direct progressive/open links only (no DRM)", true),
    X_TWITTER("X / Twitter", "Direct authorized links only", true),
    SOUNDCLOUD("SoundCloud", "DRM/ToS restricted — browser & bookmark only", true)
}

enum class AuthorizationStatus {
    DIRECT_AUTHORIZED,
    HLS_MANIFEST_OPEN,
    HTML_SOURCES_FOUND,
    RESTRICTED_PLATFORM,
    DRM_PROTECTED,
    ERROR
}

enum class DownloadStatus(val label: String) {
    QUEUED("Queued"),
    DOWNLOADING("Downloading"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled");

    val isActiveOrPending: Boolean
        get() = this == QUEUED || this == DOWNLOADING || this == PAUSED
}

data class AnalyzedStream(
    val url: String,
    val label: String,
    val formatExt: String,
    val mimeType: String,
    val category: MediaCategory,
    val resolutionLabel: String,
    val sizeBytes: Long = -1L,
    val bitrateBps: Long = -1L,
    val supportsResume: Boolean = false,
    val isHlsManifest: Boolean = false
)

data class LinkAnalysisResult(
    val sourceUrl: String,
    val title: String,
    val platform: PlatformType,
    val status: AuthorizationStatus,
    val message: String,
    val thumbnailUrl: String? = null,
    val contentType: String = "",
    val contentLengthBytes: Long = -1L,
    val supportsResume: Boolean = false,
    val streams: List<AnalyzedStream> = emptyList(),
    val analyzedAtMs: Long = System.currentTimeMillis()
)

data class OpenMediaPreset(
    val id: String,
    val title: String,
    val creator: String,
    val license: String,
    val url: String,
    val category: MediaCategory,
    val formatLabel: String,
    val qualityLabel: String,
    val approxSizeLabel: String
)

data class SupportedPlatformInfo(
    val name: String,
    val subtitle: String,
    val url: String,
    val directDownloadable: Boolean
)

data class UserSettings(
    val defaultVideoQuality: VideoQuality = VideoQuality.P720,
    val defaultAudioFormat: AudioFormat = AudioFormat.M4A,
    val defaultThreeGpProfile: ThreeGpProfile = ThreeGpProfile.QCIF_144P,
    val maxConcurrentDownloads: Int = 3,
    val wifiOnly: Boolean = false,
    val autoAnalyzeClipboard: Boolean = true,
    val notificationsEnabled: Boolean = true
)

data class ActiveConversionState(
    val isRunning: Boolean = false,
    val sourceName: String = "",
    val outputFormat: String = "",
    val progress: Float = 0f,
    val statusMessage: String = "",
    val lastOutputPath: String? = null,
    val lastError: String? = null
)

object OpenMediaCatalog {
    val supportedPlatforms = listOf(
        SupportedPlatformInfo("Direct URL", "MP4 • WebM • MP3 • M4A • 3GP", "", true),
        SupportedPlatformInfo("Wikimedia", "Creative Commons media", "https://commons.wikimedia.org", true),
        SupportedPlatformInfo("Archive.org", "Public domain vault", "https://archive.org/details/movies", true),
        SupportedPlatformInfo("YouTube", "Browse • Terms apply", "https://www.youtube.com", false),
        SupportedPlatformInfo("Facebook", "Browse • Authorized only", "https://m.facebook.com", false),
        SupportedPlatformInfo("Instagram", "Browse • Authorized only", "https://www.instagram.com", false),
        SupportedPlatformInfo("TikTok", "Browse • Authorized only", "https://www.tiktok.com", false),
        SupportedPlatformInfo("SoundCloud", "Browse • Authorized only", "https://soundcloud.com", false)
    )

    // Real, open-licensed / publicly hosted Creative Commons sample media for immediate real downloads.
    val presets = listOf(
        OpenMediaPreset(
            id = "cc_for_bigger_blazes",
            title = "For Bigger Blazes",
            creator = "Google Open Sample",
            license = "Open Sample MP4",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            category = MediaCategory.VIDEO,
            formatLabel = "MP4",
            qualityLabel = "720p HD",
            approxSizeLabel = "~2.5 MB"
        ),
        OpenMediaPreset(
            id = "cc_for_bigger_escapes",
            title = "For Bigger Escapes",
            creator = "Google Open Sample",
            license = "Open Sample MP4",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
            category = MediaCategory.VIDEO,
            formatLabel = "MP4",
            qualityLabel = "720p HD",
            approxSizeLabel = "~2.3 MB"
        ),
        OpenMediaPreset(
            id = "cc_soundhelix_1",
            title = "SoundHelix Electronic 01",
            creator = "T. Schürger",
            license = "CC-Friendly MP3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            category = MediaCategory.AUDIO,
            formatLabel = "MP3",
            qualityLabel = "128–192 kbps",
            approxSizeLabel = "~8.5 MB"
        ),
        OpenMediaPreset(
            id = "cc_soundhelix_2",
            title = "SoundHelix Ambient 02",
            creator = "T. Schürger",
            license = "CC-Friendly MP3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            category = MediaCategory.AUDIO,
            formatLabel = "MP3",
            qualityLabel = "128–192 kbps",
            approxSizeLabel = "~10 MB"
        )
    )
}
