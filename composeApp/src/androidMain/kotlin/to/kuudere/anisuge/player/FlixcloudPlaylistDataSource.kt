package com.r3ap3redit.anisurgex.player

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.r3ap3redit.anisurgex.utils.HlsPngTsStrip
import java.io.ByteArrayOutputStream

/**
 * Custom ExoPlayer / Media3 DataSource that unwraps HLS segments and masked PNG/WEBP streams
 * directly in RAM without writing temporary files to disk.
 */
@UnstableApi
class FlixcloudPlaylistDataSource(
    private val upstream: DataSource,
    private val playlistKey: () -> String? = { null },
) : DataSource {
    private var buffered: ByteArray? = null
    private var bufferedPosition = 0
    private var upstreamOpen = false
    private var resolvedUri: Uri? = null
    private var responseHeaders: Map<String, List<String>> = emptyMap()

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        buffered = null
        bufferedPosition = 0
        resolvedUri = null
        responseHeaders = emptyMap()

        val length = upstream.open(dataSpec)
        upstreamOpen = true
        val path = dataSpec.uri.path.orEmpty()
        val isWrappedSegment = dataSpec.position == 0L &&
            (path.endsWith(".png", ignoreCase = true) ||
                path.endsWith(".webp", ignoreCase = true) ||
                path.endsWith(".jpg", ignoreCase = true) ||
                path.endsWith(".jpeg", ignoreCase = true))

        if (!isWrappedSegment) return length

        val raw = ByteArrayOutputStream().use { output ->
            val chunk = ByteArray(8 * 1024)
            while (true) {
                val read = upstream.read(chunk, 0, chunk.size)
                if (read == C.RESULT_END_OF_INPUT) break
                if (read > 0) output.write(chunk, 0, read)
            }
            output.toByteArray()
        }
        resolvedUri = upstream.uri
        responseHeaders = upstream.responseHeaders
        upstream.close()
        upstreamOpen = false

        val stripped = HlsPngTsStrip.stripPngTsWrapper(raw)
        buffered = stripped
        return stripped.size.toLong()
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val data = buffered ?: return upstream.read(buffer, offset, length)
        if (bufferedPosition >= data.size) return C.RESULT_END_OF_INPUT
        val count = minOf(length, data.size - bufferedPosition)
        data.copyInto(buffer, offset, bufferedPosition, bufferedPosition + count)
        bufferedPosition += count
        return count
    }

    override fun getUri(): Uri? = resolvedUri ?: upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        if (responseHeaders.isNotEmpty()) responseHeaders else upstream.responseHeaders

    override fun close() {
        buffered = null
        bufferedPosition = 0
        resolvedUri = null
        responseHeaders = emptyMap()
        if (upstreamOpen) {
            upstreamOpen = false
            upstream.close()
        }
    }
}
