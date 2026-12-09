package com.r3ap3redit.anisurgex.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExternalPlayerTest {
    private fun request() = ExternalPlayRequest(
        url = "https://example.com/video.m3u8?token=a&other=$(literal)",
        title = "Episode",
        isLocalFile = false,
        mimeType = "video/*",
        headers = linkedMapOf(
            "referer" to "https://example.com/watch?a=1&b=2",
            "USER-AGENT" to "Player Agent/1.0",
            "Cookie" to "session=a,b; token=quoted\"value",
        ),
        subtitlePaths = listOf("/tmp/sub title.ass" to "English"),
        startPositionMs = 12_345,
    )

    @Test
    fun manualRequestsKeepFallbackByDefault() {
        assertTrue(request().allowFallback)
        assertEquals(emptyList(), desktopPlayerCandidates(request()))
        assertEquals(
            listOf("vlc", "mpv"),
            desktopPlayerCandidates(request().copy(preferredAppId = "VLC")),
        )
    }

    @Test
    fun strictRequestsOnlyIncludeThePreferredApp() {
        for (id in listOf("mpv", "vlc", "IINA")) {
            assertEquals(
                listOf(id.lowercase()),
                desktopPlayerCandidates(request().copy(preferredAppId = " $id ", allowFallback = false)),
            )
        }
        for (id in listOf(null, "", " ", "unknown", "/tmp/mpv")) {
            assertEquals(
                emptyList(),
                desktopPlayerCandidates(request().copy(preferredAppId = id, allowFallback = false)),
            )
        }
    }

    @Test
    fun mpvPreservesResumeHeadersAndLiteralArguments() {
        val request = request()
        assertEquals(
            listOf(
                "C:\\Program Files\\mpv\\mpv.exe",
                "--force-window=yes",
                "--start=12.345",
                "--sub-file=/tmp/sub title.ass",
                "--http-header-fields-append=referer: https://example.com/watch?a=1&b=2",
                "--http-header-fields-append=USER-AGENT: Player Agent/1.0",
                "--http-header-fields-append=Cookie: session=a,b; token=quoted\"value",
                "--",
                request.url,
            ),
            desktopPlayerCommand("mpv", "C:\\Program Files\\mpv\\mpv.exe", request),
        )
    }

    @Test
    fun vlcUsesItsSupportedHeaderOptionsAndResume() {
        assertEquals(
            listOf(
                "/Applications/VLC.app/Contents/MacOS/VLC",
                "--start-time=12.345",
                "--sub-file=/tmp/sub title.ass",
                "--http-referrer=https://example.com/watch?a=1&b=2",
                "--http-user-agent=Player Agent/1.0",
                "--",
                request().url,
            ),
            desktopPlayerCommand("vlc", "/Applications/VLC.app/Contents/MacOS/VLC", request()),
        )
    }

    @Test
    fun localFileUrisAreDecodedAndNegativeResumeIsClamped() {
        val file = java.io.File(System.getProperty("java.io.tmpdir"), "video one.mkv").absoluteFile
        val args = desktopPlayerCommand(
            "mpv", "/usr/bin/mpv",
            request().copy(
                url = file.toURI().toASCIIString(), isLocalFile = true,
                startPositionMs = -1, headers = null, subtitlePaths = emptyList(),
            ),
        )
        assertEquals(
            listOf("/usr/bin/mpv", "--force-window=yes", "--start=0.000", "--", file.path),
            args,
        )
    }

    @Test
    fun iinaUsesBundledCliWithResumeSubtitlesHeadersAndLiteralArguments() {
        val executable = "/Applications/IINA.app/Contents/MacOS/iina-cli"
        assertEquals(
            listOf(
                executable,
                "--no-stdin",
                "--mpv-start=12.345",
                "--mpv-sub-files=/tmp/sub title.ass",
                "--mpv-http-header-fields=referer: https://example.com/watch?a=1&b=2," +
                    "USER-AGENT: Player Agent/1.0,Cookie: session=a\\,b; token=quoted\"value",
                request().url,
            ),
            desktopPlayerCommand("iina", executable, request()),
        )
        assertNull(desktopPlayerCommand("unknown", "/tmp/unknown", request()))
    }

    @Test
    fun iinaEscapesListSeparatorsWithoutShellQuotingOrChangingBackslashes() {
        val executable = "/Applications/IINA.app/Contents/MacOS/iina-cli"
        val request = request().copy(
            subtitlePaths = listOf("/tmp/sub: title\\literal$(name).ass" to "English"),
            headers = linkedMapOf("Cookie" to "first=a,b; path=\\literal; quoted=\"x\""),
        )
        assertEquals(
            listOf(
                executable,
                "--no-stdin",
                "--mpv-start=12.345",
                "--mpv-sub-files=/tmp/sub\\: title\\literal$(name).ass",
                "--mpv-http-header-fields=Cookie: first=a\\,b; path=\\literal; quoted=\"x\"",
                request.url,
            ),
            desktopPlayerCommand("iina", executable, request),
        )
    }

    @Test
    fun iinaDecodesLocalFilesAndOmitsAbsentSubtitlesAndHeaders() {
        val file = java.io.File(System.getProperty("java.io.tmpdir"), "video one.mkv").absoluteFile
        val executable = "/Applications/IINA.app/Contents/MacOS/iina-cli"
        for (headers in listOf(null, emptyMap<String, String>())) {
            assertEquals(
                listOf(executable, "--no-stdin", "--mpv-start=0.000", file.path),
                desktopPlayerCommand(
                    "iina", executable,
                    request().copy(
                        url = file.toURI().toASCIIString(), isLocalFile = true,
                        startPositionMs = -1, headers = headers, subtitlePaths = emptyList(),
                    ),
                ),
            )
        }
    }

    @Test
    fun knownPathsPointAtPlayerExecutablesRatherThanAppBundles() {
        assertEquals(
            listOf("/Applications/IINA.app/Contents/MacOS/iina-cli"),
            desktopPlayerPaths("iina", "mac os x", "/Users/test"),
        )
        assertEquals(
            listOf("/Applications/VLC.app/Contents/MacOS/VLC"),
            desktopPlayerPaths("vlc", "mac os x", "/Users/test"),
        )
        assertTrue("C:\\Program Files\\VideoLAN\\VLC\\vlc.exe" in desktopPlayerPaths("vlc", "windows 11", "C:\\Users\\test"))
        assertTrue("C:\\Users\\test\\AppData\\Local\\Programs\\mpv\\mpv.exe" in desktopPlayerPaths("mpv", "windows 11", "C:\\Users\\test"))
        assertEquals(listOf("/opt/homebrew/bin/mpv", "/usr/local/bin/mpv"), desktopPlayerPaths("mpv", "mac os x", "/Users/test"))
        assertTrue(desktopPlayerPaths("iina", "linux", "/home/test").isEmpty())
    }
}
