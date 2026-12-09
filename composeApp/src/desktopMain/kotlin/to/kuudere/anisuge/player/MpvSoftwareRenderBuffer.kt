package com.r3ap3redit.anisurgex.player

import com.sun.jna.Memory

internal class MpvSoftwareRenderBuffer(val width: Int, val height: Int) : AutoCloseable {
    val byteCount = width.toLong() * height * 4
    val bytes: ByteArray
    private val memory: Memory
    val params: Array<mpv_render_param>
    private var closed = false

    init {
        require(width > 0 && height > 0 && byteCount in 1..Int.MAX_VALUE.toLong())
        bytes = ByteArray(byteCount.toInt())
        val metadataOffset = (byteCount + 7) and -8L
        memory = Memory(metadataOffset + 24)
        try {
            val size = memory.share(metadataOffset, 8)
            size.setInt(0, width)
            size.setInt(4, height)
            val stride = memory.share(metadataOffset + 8, 8)
            stride.setLong(0, width * 4L)
            val format = memory.share(metadataOffset + 16, 5)
            format.setString(0, "bgra")
            params = mpv_render_param().toArray(5)
            params[0].type = 17
            params[0].data = size
            params[1].type = 18
            params[1].data = format
            params[2].type = 19
            params[2].data = stride
            params[3].type = 20
            params[3].data = memory
            params[4].type = 0
            params[4].data = null
        } catch (error: Throwable) {
            memory.close()
            throw error
        }
    }

    fun readPixels(): ByteArray {
        check(!closed)
        memory.read(0, bytes, 0, bytes.size)
        return bytes
    }

    override fun close() {
        if (closed) return
        closed = true
        params.forEach { it.data = null }
        memory.close()
    }
}
