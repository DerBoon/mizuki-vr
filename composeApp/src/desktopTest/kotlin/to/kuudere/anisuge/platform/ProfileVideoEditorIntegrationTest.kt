package com.r3ap3redit.anisurgex.platform

import java.io.File
import java.net.URI
import java.nio.file.Files
import kotlinx.coroutines.*
import kotlin.test.*
import org.junit.Assume.assumeTrue

class ProfileVideoEditorIntegrationTest {
    private fun command(vararg args: String): ByteArray {
        val log = File.createTempFile("pfp-test-", ".log")
        try {
            val process = ProcessBuilder(*args).redirectError(log).start()
            val bytes = process.inputStream.readBytes()
            check(process.waitFor() == 0) { log.readText() }
            return bytes
        } finally { log.delete() }
    }
    private fun fixture(dir: File, name: String, size: String, duration: String, filter: String? = null): File {
        val output = File(dir, "$name.mp4")
        command(* (listOf("ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", "color=red:s=$size:r=24",
            "-f", "lavfi", "-i", "sine=frequency=440", "-t", duration) +
            (filter?.let { listOf("-vf", it) } ?: emptyList()) +
            listOf("-c:v", "libx264", "-pix_fmt", "yuv420p", "-c:a", "aac", output.path)).toTypedArray())
        return output
    }
    private fun pixel(file: File): List<Int> = command("ffmpeg", "-v", "error", "-i", file.path,
        "-frames:v", "1", "-vf", "scale=1:1", "-pix_fmt", "rgb24", "-f", "rawvideo", "-").take(3).map { it.toInt() and 255 }
    private fun assumeTools() { assumeTrue(runCatching { command("ffmpeg", "-version"); command("ffprobe", "-version"); true }.getOrDefault(false)) }
    private fun pick(file: File) = ChatImagePick(file.readBytes(), "video/mp4", file.name, file.length())

    @Test
    fun cropAndTimeSelectionAreAppliedToTheReviewedWebm() = runBlocking {
        assumeTools()
        val dir = Files.createTempDirectory("profile-editor-test-").toFile()
        var source: ProfileVideoSource? = null
        try {
            val input = fixture(dir, "landscape", "480x240", "4",
                "drawbox=x=240:y=0:w=240:h=240:color=blue:t=fill,drawbox=x=0:y=0:w=iw:h=ih:color=lime:t=fill:enable='gte(t,2)'")
            val opened = ProfileVideoSource.open(pick(input)); source = opened
            val blue = opened.prepare(ProfileVideoSelection(0.5, 1.5, ProfileVideoCrop(0.5, 0.0)))
            assertEquals("video/webm", blue.pick.mimeType)
            assertEquals(blue.pick.bytes.size.toLong(), blue.pick.sizeBytes)
            assertTrue(blue.pick.sizeBytes in 1..PROFILE_VIDEO_MAX_BYTES)
            assertEquals(blue.metadata.width, blue.metadata.height)
            assertTrue(blue.metadata.durationSeconds in 0.9..1.15)
            val bluePixel = pixel(File(URI(blue.previewUrl)))
            assertTrue(bluePixel[2] > 200 && bluePixel[0] < 30, "Wrong crop: $bluePixel")
            val streams = command("ffprobe", "-v", "error", "-show_entries", "stream=codec_name,codec_type",
                "-of", "csv=p=0", File(URI(blue.previewUrl)).path).decodeToString()
            assertTrue("vp9,video" in streams || "vp8,video" in streams, streams)
            assertFalse("audio" in streams, streams)
            val green = opened.prepare(ProfileVideoSelection(2.5, 3.5, ProfileVideoCrop.centered(opened.metadata)))
            val greenPixel = pixel(File(URI(green.previewUrl)))
            assertTrue(greenPixel[1] > 200 && greenPixel[0] < 30 && greenPixel[2] < 30, "Wrong time: $greenPixel")
            assertFalse(blue.pick.bytes.contentEquals(green.pick.bytes))
        } finally { source?.close(); dir.deleteRecursively() }
    }

    @Test
    fun portraitRotatedSquareShortAndTenSecondSourcesExportAndCleanUp() = runBlocking {
        assumeTools()
        val dir = Files.createTempDirectory("profile-editor-shapes-").toFile()
        try {
            val landscape = fixture(dir, "original", "480x240", "1", "drawbox=x=240:y=0:w=240:h=240:color=blue:t=fill")
            val rotated = File(dir, "rotated.mp4")
            command(ws.schild.jave.process.ffmpeg.DefaultFFMPEGLocator().executablePath, "-v", "error", "-y", "-i", landscape.path, "-c", "copy", "-metadata:s:v:0", "rotate=90", rotated.path)
            val sources = listOf(fixture(dir, "portrait", "240x480", "1", "drawbox=x=0:y=240:w=240:h=240:color=blue:t=fill"), rotated,
                fixture(dir, "square", "240x240", "1"), fixture(dir, "short", "240x240", "0.25"),
                fixture(dir, "long", "240x240", "12"))
            for (file in sources) {
                val source = ProfileVideoSource.open(pick(file))
                val inputPath = File(URI(source.previewUrl))
                var outputPath: File? = null
                try {
                    if (file == rotated) { assertEquals(240, source.metadata.width); assertEquals(480, source.metadata.height) }
                    val start = if (file.name == "long.mp4") 2.0 else 0.0
                    val end = minOf(source.metadata.durationSeconds, start + 10)
                    val selectedCrop = when {
                        file == rotated -> ProfileVideoCrop(0.0, 0.0)
                        file.name == "portrait.mp4" -> ProfileVideoCrop(0.0, 0.5)
                        else -> ProfileVideoCrop.centered(source.metadata)
                    }
                    val output = source.prepare(ProfileVideoSelection(start, end, selectedCrop))
                    outputPath = File(URI(output.previewUrl))
                    assertEquals(output.metadata.width, output.metadata.height)
                    assertTrue(output.metadata.durationSeconds <= 10.15)
                    assertTrue(kotlin.math.abs(output.metadata.durationSeconds - (end - start)) < 0.16)
                    assertTrue(output.pick.sizeBytes <= PROFILE_VIDEO_MAX_BYTES)
                    if (file == rotated || file.name == "portrait.mp4") {
                        val color = pixel(outputPath)
                        assertTrue(color[2] > 200 && color[0] < 30, "Orientation/crop mismatch for ${file.name}: $color")
                    }
                } finally { source.close() }
                assertFalse(inputPath.exists(), "Input leaked after closing")
                assertFalse(outputPath.exists(), "Export leaked after closing")
            }
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun vp8FallbackAndCancellationLeaveNoWorkingFiles() = runBlocking {
        assumeTools()
        val dir = Files.createTempDirectory("profile-editor-cancel-").toFile()
        try {
            val file = fixture(dir, "source", "480x240", "12")
            val meta = readProfileVideoMetadata(file.path)
            val selection = ProfileVideoSelection(1.0, 2.0, ProfileVideoCrop.centered(meta))
            val vp8 = File(dir, "fallback.webm")
            assertEquals(0, encodeProfileVideo(file.path, vp8.path, meta, selection, 256, 36, false, false, false))
            val codec = command("ffprobe", "-v", "error", "-show_entries", "stream=codec_name", "-of", "csv=p=0", vp8.path).decodeToString()
            assertTrue("vp8" in codec, codec)
            val source = ProfileVideoSource.open(pick(file))
            val input = File(URI(source.previewUrl))
            val job = launch { source.prepare(ProfileVideoSelection(0.0, 10.0, ProfileVideoCrop.centered(meta))) }
            delay(50)
            job.cancelAndJoin()
            source.close()
            assertFalse(input.parentFile.exists(), "Cancelled edit leaked temporary files")
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun invalidInputAndInvalidTrimAreRejectedWithoutLeakingFiles() = runBlocking {
        assumeTools()
        val dir = File(profileVideoCacheDirectory()).apply { mkdirs() }
        val existing = dir.list()?.toSet().orEmpty()
        assertFails { ProfileVideoSource.open(ChatImagePick("not a video".encodeToByteArray(), "video/mp4", "bad.mp4", 11)) }
        assertEquals(existing, dir.list()?.toSet().orEmpty())
        val meta = ProfileVideoMetadata(30.0, 480, 240)
        assertFailsWith<IllegalArgumentException> { ProfileVideoSelection(0.0, 11.0, ProfileVideoCrop(0.0, 0.0)).validated(meta) }
        assertFailsWith<IllegalArgumentException> { ProfileVideoSelection(2.0, 2.1, ProfileVideoCrop(0.0, 0.0)).validated(meta) }
        val short = ProfileVideoMetadata(0.25, 240, 240)
        assertEquals(0.25, ProfileVideoSelection(0.0, 0.25, ProfileVideoCrop(0.0, 0.0)).validated(short).endSeconds)
    }
}
