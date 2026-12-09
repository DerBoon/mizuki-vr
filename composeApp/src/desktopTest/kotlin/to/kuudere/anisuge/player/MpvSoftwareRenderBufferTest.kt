package com.r3ap3redit.anisurgex.player

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class MpvSoftwareRenderBufferTest {
    @Test
    fun packsDimensionsFormatStrideAndPixelsForMpv() {
        MpvSoftwareRenderBuffer(2, 3).use { buffer ->
            assertEquals(24L, buffer.byteCount)
            assertEquals(5, buffer.params.size)
            assertEquals(17, buffer.params[0].type)
            assertEquals(2, buffer.params[0].data!!.getInt(0))
            assertEquals(3, buffer.params[0].data!!.getInt(4))
            assertEquals("bgra", buffer.params[1].data!!.getString(0))
            assertEquals(8L, buffer.params[2].data!!.getLong(0))
            assertEquals(0, buffer.params.last().type)
            assertNull(buffer.params.last().data)
            val expected = ByteArray(24) { it.toByte() }
            buffer.params[3].data!!.write(0, expected, 0, expected.size)
            assertContentEquals(expected, buffer.readPixels())
            assertSame(buffer.bytes, buffer.readPixels())
        }
    }

    @Test
    fun closesNativeStorageAndRejectsReadsAfterClose() {
        val buffer = MpvSoftwareRenderBuffer(16, 16)
        buffer.close()
        buffer.close()
        buffer.params.forEach { assertNull(it.data) }
        assertFailsWith<IllegalStateException> { buffer.readPixels() }
    }

    @Test
    fun rejectsInvalidAndOverflowingDimensionsBeforeAllocation() {
        assertFailsWith<IllegalArgumentException> { MpvSoftwareRenderBuffer(0, 1) }
        assertFailsWith<IllegalArgumentException> { MpvSoftwareRenderBuffer(-1, 1) }
        assertFailsWith<IllegalArgumentException> { MpvSoftwareRenderBuffer(Int.MAX_VALUE, 2) }
    }
}
