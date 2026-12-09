package com.r3ap3redit.anisurgex.platform

import android.media.MediaCodec
import android.media.MediaMuxer
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.MediaFormatUtil
import androidx.media3.effect.Crop
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Muxer
import androidx.media3.muxer.MuxerException
import androidx.media3.transformer.*
import com.google.common.collect.ImmutableList
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlinx.coroutines.*

/** RxFFmpeg 4.9.0 has no libvpx. Media3 uses Android's VP9/VP8 encoders and an actual WebM muxer. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal suspend fun encodeProfileWebm(input: String, output: String, meta: ProfileVideoMetadata,
    selection: ProfileVideoSelection, scale: Int, vp9: Boolean, keepAudio: Boolean = false, chatQuality: Boolean = false): Int {
    val duration = meta.durationSeconds.coerceAtLeast(1.0)
    val fitBitrate = (((12L * 1024 * 1024 * 8) / duration).toInt() - 128_000).coerceIn(350_000, 2_000_000)
    val bitrates = if (chatQuality) listOf(fitBitrate, fitBitrate / 2, (fitBitrate / 4).coerceAtLeast(250_000)) else listOf(0)
    val codecs = if (chatQuality) listOf(MimeTypes.VIDEO_AV1, MimeTypes.VIDEO_VP9) else listOf(if (vp9) MimeTypes.VIDEO_VP9 else MimeTypes.VIDEO_VP8)
    var last = 1
    for (mime in codecs) {
        if (EncoderSelector.DEFAULT.selectEncoderInfos(mime).isEmpty()) continue
        for (bitrate in bitrates) {
            java.io.File(output).delete()
            last = encodeProfileWebmOnce(input, output, meta, selection, scale, mime, keepAudio, chatQuality, bitrate)
            if (last != 0) break
            if (!chatQuality || java.io.File(output).length() <= CHAT_VIDEO_MAX_BYTES) return 0
        }
    }
    return if (java.io.File(output).length() in 1..CHAT_VIDEO_MAX_BYTES) 0 else last
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private suspend fun encodeProfileWebmOnce(input: String, output: String, meta: ProfileVideoMetadata,
    selection: ProfileVideoSelection, scale: Int, mime: String, keepAudio: Boolean, chatQuality: Boolean, chatBitrate: Int): Int = withContext(Dispatchers.Main.immediate) {
    if (EncoderSelector.DEFAULT.selectEncoderInfos(mime).isEmpty()) return@withContext -2
    val edit = if (chatQuality) {
        ProfileVideoSelection(0.0, meta.durationSeconds.coerceAtLeast(0.1), selection.crop)
    } else {
        selection.validated(meta)
    }
    val side = (kotlin.math.min(meta.width, meta.height) * edit.crop.side).toInt() / 2 * 2
    val x = (edit.crop.left * meta.width).toInt() / 2 * 2
    val y = (edit.crop.top * meta.height).toInt() / 2 * 2
    val crop = Crop((2.0 * x / meta.width - 1).toFloat(), (2.0 * (x + side) / meta.width - 1).toFloat(),
        (1 - 2.0 * (y + side) / meta.height).toFloat(), (1 - 2.0 * y / meta.height).toFloat())
    val item = MediaItem.Builder().setUri(java.io.File(input).toURI().toString())
        .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs((edit.startSeconds * 1000).toLong())
            .setEndPositionMs((edit.endSeconds * 1000).toLong()).build()).build()
    val canKeepAudio = keepAudio && EncoderSelector.DEFAULT.selectEncoderInfos(MimeTypes.AUDIO_OPUS).isNotEmpty()
    val edited = if (chatQuality) {
        val height = meta.height / 2 * 2
        EditedMediaItem.Builder(item).setRemoveAudio(!canKeepAudio)
            .setEffects(Effects(emptyList(), listOf(
                Presentation.createForHeight(height.coerceAtLeast(2)),
            ))).build()
    } else {
        EditedMediaItem.Builder(item).setRemoveAudio(!canKeepAudio).setFrameRate(24)
            .setEffects(Effects(emptyList(), listOf(crop,
                Presentation.createForWidthAndHeight(scale, scale, Presentation.LAYOUT_SCALE_TO_FIT),
                FrameDropEffect.createDefaultFrameDropEffect(24f)))).build()
    }
    val bitrate = if (chatQuality) chatBitrate else when { scale >= 512 -> 700_000; scale >= 384 -> 500_000; scale >= 320 -> 350_000; else -> 250_000 }
    suspendCancellableCoroutine { continuation ->
        val transformer = Transformer.Builder(androidAppContext)
            .setVideoMimeType(mime)
            .apply { if (canKeepAudio) setAudioMimeType(MimeTypes.AUDIO_OPUS) }
            .setEncoderFactory(DefaultEncoderFactory.Builder(androidAppContext).setEnableFallback(false)
                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).build()).build())
            .setMuxerFactory(ProfileWebmMuxerFactory())
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (continuation.isActive) continuation.resume(0)
                }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    android.util.Log.w("ProfileWebm", "WebM export failed", exportException)
                    if (continuation.isActive) continuation.resume(1)
                }
            }).build()
        continuation.invokeOnCancellation {
            // Transformer operations must run on its application looper, including cancellation.
            if (Looper.myLooper() == Looper.getMainLooper()) transformer.cancel()
            else Handler(Looper.getMainLooper()).post { transformer.cancel() }
        }
        try { transformer.start(edited, output) }
        catch (e: Exception) {
            transformer.cancel()
            if (continuation.isActive) continuation.resume(1)
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private class ProfileWebmMuxerFactory : Muxer.Factory {
    override fun create(path: String): Muxer = try { ProfileWebmMuxer(path) }
        catch (e: Exception) { throw MuxerException("Could not create WebM", e) }
    override fun getSupportedSampleMimeTypes(trackType: Int): ImmutableList<String> = when (trackType) {
        C.TRACK_TYPE_VIDEO -> ImmutableList.of(MimeTypes.VIDEO_AV1, MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_VP8)
        C.TRACK_TYPE_AUDIO -> ImmutableList.of(MimeTypes.AUDIO_OPUS)
        else -> ImmutableList.of()
    }
}

/** Video plus optional Opus. Muxer starts on the first sample so both tracks can be added first. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private class ProfileWebmMuxer(path: String) : Muxer {
    private val muxer = MediaMuxer(path, MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM)
    private var started = false
    private var closed = false
    override fun addTrack(format: Format): Int = try {
        check(!started && !closed)
        val mime = format.sampleMimeType
        check(mime == MimeTypes.VIDEO_VP9 || mime == MimeTypes.VIDEO_VP8 || mime == MimeTypes.VIDEO_AV1 || mime == MimeTypes.AUDIO_OPUS)
        muxer.addTrack(MediaFormatUtil.createMediaFormatFromFormat(format))
    } catch (e: Exception) { throw MuxerException("Could not add WebM track", e) }
    override fun writeSampleData(trackId: Int, byteBuffer: ByteBuffer, bufferInfo: BufferInfo) {
        try {
            if (!started) {
                muxer.start()
                started = true
            }
            val platformBufferInfo = MediaCodec.BufferInfo().apply {
                set(0, bufferInfo.size, bufferInfo.presentationTimeUs, bufferInfo.flags)
            }
            muxer.writeSampleData(trackId, byteBuffer, platformBufferInfo)
        }
        catch (e: Exception) { throw MuxerException("Could not write WebM", e) }
    }
    override fun addMetadataEntry(metadataEntry: Metadata.Entry) = Unit
    override fun close() {
        if (closed) return
        closed = true
        try { if (started) muxer.stop() }
        catch (e: Exception) { throw MuxerException("Could not finish WebM", e) }
        finally { muxer.release() }
    }
}
