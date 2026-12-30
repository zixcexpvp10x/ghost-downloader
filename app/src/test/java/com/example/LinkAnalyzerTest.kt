package com.example

import com.example.data.model.AuthorizationStatus
import com.example.data.model.MediaCategory
import com.example.data.model.PlatformType
import com.example.data.model.UserSettings
import com.example.engine.LinkAnalyzerService
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkAnalyzerTest {

    private val analyzer = LinkAnalyzerService()

    @Test
    fun defaultSettings_neverAutoAnalyzesClipboard() {
        assertFalse(UserSettings().autoAnalyzeClipboard)
    }

    @Test
    fun extractFirstUrl_handlesShareTextAndTrailingPunctuation() {
        val raw = "Watch this cool open video: https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4."
        assertEquals(
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            analyzer.extractFirstUrl(raw)
        )
    }

    @Test
    fun detectPlatform_checksRestrictedPortalsBeforeExtension() {
        assertEquals(PlatformType.YOUTUBE, analyzer.detectPlatform("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals(PlatformType.YOUTUBE, analyzer.detectPlatform("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(PlatformType.YOUTUBE, analyzer.detectPlatform("https://m.youtube.com/watch?v=fake.mp4"))
        assertEquals(PlatformType.YOUTUBE, analyzer.detectPlatform("https://rr1---sn.googlevideo.com/videoplayback"))
        assertEquals(PlatformType.FACEBOOK, analyzer.detectPlatform("https://www.facebook.com/watch/?v=12345"))
        assertEquals(PlatformType.FACEBOOK, analyzer.detectPlatform("https://fb.watch/abc123/"))
        assertEquals(PlatformType.INSTAGRAM, analyzer.detectPlatform("https://www.instagram.com/reel/xyz/"))
        assertEquals(PlatformType.TIKTOK, analyzer.detectPlatform("https://www.tiktok.com/@user/video/123"))
        assertEquals(PlatformType.SOUNDCLOUD, analyzer.detectPlatform("https://soundcloud.com/artist/track"))
        assertEquals(PlatformType.DIRECT_MEDIA, analyzer.detectPlatform("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"))
    }

    @Test
    fun analyze_restrictedPlatformsReturnHonestStatusWithNoStreams() = runTest {
        val urls = listOf(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ",
            "https://www.facebook.com/watch/?v=12345",
            "https://www.instagram.com/reel/xyz/",
            "https://www.tiktok.com/@user/video/123"
        )
        for (url in urls) {
            val result = analyzer.analyze(url)
            assertEquals("Expected RESTRICTED_PLATFORM for $url", AuthorizationStatus.RESTRICTED_PLATFORM, result.status)
            assertTrue("Expected no fake streams for $url", result.streams.isEmpty())
            assertTrue("Expected clear restricted explanation for $url", result.message.contains("restricted", ignoreCase = true))
        }
    }

    @Test
    fun analyze_httpOnlyAndInvalidUrlsReturnError() = runTest {
        val httpResult = analyzer.analyze("http://example.com/video.mp4")
        assertEquals(AuthorizationStatus.ERROR, httpResult.status)

        val invalidResult = analyzer.analyze("not a valid url")
        assertEquals(AuthorizationStatus.ERROR, invalidResult.status)
    }

    @Test
    fun analyze_realAuthorizedOpenMediaStreams() = runTest {
        val mp4Url = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4"
        val mp4Result = analyzer.analyze(mp4Url)
        assertEquals(AuthorizationStatus.DIRECT_AUTHORIZED, mp4Result.status)
        assertTrue(mp4Result.streams.isNotEmpty())
        assertEquals("mp4", mp4Result.streams.first().formatExt)
        assertEquals(MediaCategory.VIDEO, mp4Result.streams.first().category)
        assertTrue(mp4Result.contentLengthBytes > 1_000_000L)
        assertTrue(mp4Result.supportsResume)

        val sintelUrl = "https://media.w3.org/2010/05/sintel/trailer.mp4"
        val sintelResult = analyzer.analyze(sintelUrl)
        assertEquals(AuthorizationStatus.DIRECT_AUTHORIZED, sintelResult.status)
        assertTrue(sintelResult.contentLengthBytes > 4_000_000L)
        assertTrue(sintelResult.supportsResume)

        val mp3Url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
        val mp3Result = analyzer.analyze(mp3Url)
        assertEquals(AuthorizationStatus.DIRECT_AUTHORIZED, mp3Result.status)
        assertTrue(mp3Result.streams.isNotEmpty())
        assertEquals("mp3", mp3Result.streams.first().formatExt)
        assertEquals(MediaCategory.AUDIO, mp3Result.streams.first().category)
        assertTrue(mp3Result.contentLengthBytes > 8_000_000L)
        assertTrue(mp3Result.supportsResume)
    }
}
