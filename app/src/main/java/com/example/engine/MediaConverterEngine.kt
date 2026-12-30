package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.ActiveConversionState
import com.example.data.model.MediaCategory
import com.example.data.model.ThreeGpProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-device real media converter powered by Android MediaExtractor & MediaMuxer.
 * Zero cloud uploads, zero simulated progress bars.
 */
class MediaConverterEngine(private val context: Context) {

    private val _state = MutableStateFlow(ActiveConversionState())
    val state: StateFlow<ActiveConversionState> = _state.asStateFlow()
    private val cancelFlag = AtomicBoolean(false)

    fun cancelCurrent() {
        cancelFlag.set(true)
    }

    fun clearBanner() {
        _state.value = ActiveConversionState()
    }

    fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx) ?: "selected_media.mp4"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "selected_media.mp4"
    }

    suspend fun copyUriToTemp(uri: Uri, nameHint: String): File? = withContext(Dispatchers.IO) {
        return@withContext try {
            val safeName = FileActionsHelper.sanitizeFileName(nameHint, "mp4")
            val dest = File(FileActionsHelper.getTempDir(context), "src_${System.currentTimeMillis()}_$safeName")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { out -> input.copyTo(out) }
            } ?: return@withContext null
            dest
        } catch (_: Exception) {
            null
        }
    }

    suspend fun extractAudioM4a(sourceFile: File, displayTitle: String): File? = withContext(Dispatchers.IO) {
        cancelFlag.set(false)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            _state.value = ActiveConversionState(lastError = "Source file is missing or empty.")
            return@withContext null
        }

        val outDir = FileActionsHelper.getSubDir(context, MediaCategory.AUDIO)
        val baseTitle = displayTitle.substringBeforeLast('.')
        val outFile = FileActionsHelper.uniqueTargetFile(
            outDir,
            FileActionsHelper.sanitizeFileName("${baseTitle}_audio.m4a", "m4a")
        )

        _state.value = ActiveConversionState(
            isRunning = true,
            sourceName = displayTitle,
            outputFormat = "M4A Audio",
            progress = 0.05f,
            statusMessage = "Inspecting audio track…"
        )

        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        try {
            extractor = MediaExtractor().apply { setDataSource(sourceFile.absolutePath) }
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) {
                _state.value = ActiveConversionState(lastError = "No audio track found in this media file.")
                return@withContext null
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime != MediaFormat.MIMETYPE_AUDIO_AAC) {
                _state.value = ActiveConversionState(
                    lastError = "Source audio codec is $mime. Lossless M4A remux requires AAC audio."
                )
                return@withContext null
            }

            val durationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
            } else {
                -1L
            }

            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val bufferSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
            } else {
                256 * 1024
            }
            val buffer = ByteBuffer.allocate(bufferSize)
            val info = MediaCodec.BufferInfo()

            while (!cancelFlag.get()) {
                info.offset = 0
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.size = sampleSize
                info.presentationTimeUs = extractor.sampleTime
                info.flags = extractor.sampleFlags
                muxer.writeSampleData(muxTrack, buffer, info)
                if (durationUs > 0L) {
                    val pct = (info.presentationTimeUs.toFloat() / durationUs.toFloat()).coerceIn(0f, 0.99f)
                    _state.value = _state.value.copy(
                        progress = pct,
                        statusMessage = "Extracting AAC audio stream (${(pct * 100).toInt()}%)…"
                    )
                }
                extractor.advance()
            }

            if (cancelFlag.get()) {
                outFile.delete()
                _state.value = ActiveConversionState(statusMessage = "Extraction cancelled.")
                return@withContext null
            }

            muxer.stop()
            muxer.release()
            muxer = null
            extractor.release()
            extractor = null

            _state.value = ActiveConversionState(
                isRunning = false,
                sourceName = displayTitle,
                outputFormat = "M4A Audio",
                progress = 1f,
                statusMessage = "Saved ${outFile.name} (${FileActionsHelper.formatBytes(outFile.length())})",
                lastOutputPath = outFile.absolutePath
            )
            outFile
        } catch (e: Exception) {
            outFile.delete()
            _state.value = ActiveConversionState(
                lastError = "Audio extraction failed: ${e.localizedMessage ?: "Unsupported container"}"
            )
            null
        } finally {
            try { muxer?.release() } catch (_: Exception) {}
            try { extractor?.release() } catch (_: Exception) {}
        }
    }

    /**
     * Converts a local MP4/video file into a real `.3gp` (MUXER_OUTPUT_3GPP) container.
     * Supports H.264/MPEG-4/H.263 video & AAC/AMR audio tracks compatible with 3GP feature phones.
     */
    suspend fun convertFileTo3gp(
        sourceFile: File,
        displayTitle: String,
        profile: ThreeGpProfile
    ): File? = withContext(Dispatchers.IO) {
        cancelFlag.set(false)
        if (!sourceFile.exists() || sourceFile.length() == 0L) {
            _state.value = ActiveConversionState(lastError = "Source video file is missing or empty.")
            return@withContext null
        }

        val outDir = FileActionsHelper.getSubDir(context, MediaCategory.THREE_GP)
        val baseTitle = displayTitle.substringBeforeLast('.')
        val outFile = FileActionsHelper.uniqueTargetFile(
            outDir,
            FileActionsHelper.sanitizeFileName("${baseTitle}_${profile.shortLabel.replace(" ", "_")}.3gp", "3gp")
        )

        _state.value = ActiveConversionState(
            isRunning = true,
            sourceName = displayTitle,
            outputFormat = profile.shortLabel,
            progress = 0.05f,
            statusMessage = "Preparing 3GP container (${profile.label})…"
        )

        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        try {
            extractor = MediaExtractor().apply { setDataSource(sourceFile.absolutePath) }
            val trackMap = mutableMapOf<Int, Int>()
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_3GPP)

            var maxDurationUs = -1L
            var hasCompatibleVideo = false
            var hasCompatibleAudio = false

            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                val dur = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else -1L
                if (dur > maxDurationUs) maxDurationUs = dur

                val supportedVideo = mime in setOf(
                    MediaFormat.MIMETYPE_VIDEO_AVC,
                    MediaFormat.MIMETYPE_VIDEO_MPEG4,
                    MediaFormat.MIMETYPE_VIDEO_H263
                )
                val supportedAudio = mime in setOf(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    MediaFormat.MIMETYPE_AUDIO_AMR_NB,
                    MediaFormat.MIMETYPE_AUDIO_AMR_WB
                )
                if (supportedVideo || supportedAudio) {
                    val dstTrack = muxer.addTrack(fmt)
                    trackMap[i] = dstTrack
                    extractor.selectTrack(i)
                    if (supportedVideo) hasCompatibleVideo = true
                    if (supportedAudio) hasCompatibleAudio = true
                }
            }

            if (!hasCompatibleVideo && !hasCompatibleAudio) {
                _state.value = ActiveConversionState(
                    lastError = "No 3GP-compatible tracks found (requires H.264/MPEG-4/H.263 video or AAC/AMR audio)."
                )
                return@withContext null
            }

            muxer.start()
            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()
            var frameCount = 0

            while (!cancelFlag.get()) {
                val srcTrack = extractor.sampleTrackIndex
                if (srcTrack < 0) break
                val dstTrack = trackMap[srcTrack]
                if (dstTrack != null) {
                    info.offset = 0
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    info.size = sampleSize
                    info.presentationTimeUs = extractor.sampleTime
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, info)
                    frameCount++
                    if (frameCount % 20 == 0 && maxDurationUs > 0L) {
                        val pct = (info.presentationTimeUs.toFloat() / maxDurationUs.toFloat()).coerceIn(0f, 0.99f)
                        _state.value = _state.value.copy(
                            progress = pct,
                            statusMessage = "Packaging 3GP container (${(pct * 100).toInt()}%)…"
                        )
                    }
                }
                extractor.advance()
            }

            if (cancelFlag.get()) {
                outFile.delete()
                _state.value = ActiveConversionState(statusMessage = "3GP conversion cancelled.")
                return@withContext null
            }

            muxer.stop()
            muxer.release()
            muxer = null
            extractor.release()
            extractor = null

            val outSize = outFile.length()
            if (outSize <= 0L) {
                outFile.delete()
                _state.value = ActiveConversionState(lastError = "Generated 3GP file was empty.")
                return@withContext null
            }

            _state.value = ActiveConversionState(
                isRunning = false,
                sourceName = displayTitle,
                outputFormat = profile.shortLabel,
                progress = 1f,
                statusMessage = "Created ${outFile.name} (${FileActionsHelper.formatBytes(outSize)}) • Profile ${profile.label}",
                lastOutputPath = outFile.absolutePath
            )
            outFile
        } catch (e: Exception) {
            outFile.delete()
            _state.value = ActiveConversionState(
                lastError = "3GP packaging failed: ${e.localizedMessage ?: "Incompatible codec"}"
            )
            null
        } finally {
            try { muxer?.release() } catch (_: Exception) {}
            try { extractor?.release() } catch (_: Exception) {}
        }
    }
}
