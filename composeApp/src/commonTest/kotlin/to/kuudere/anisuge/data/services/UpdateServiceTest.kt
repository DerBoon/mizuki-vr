package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.UpdateFileInfo
import com.r3ap3redit.anisurgex.data.models.UpdateResponse
import com.r3ap3redit.anisurgex.platform.AppUpdateProgress
import com.r3ap3redit.anisurgex.platform.UpdatePhase
import kotlin.test.*

class UpdateServiceTest {
    @Test fun newerBuildWithSameVersionIsNotAvailable() {
        assertFalse(UpdateResponse(version = "0.54.6", build = 156).hasNewerVersion("0.54.6"))
    }
    @Test fun versionNameIgnoresAllBuildNumbers() {
        assertTrue(UpdateResponse(version = "9.0.0", buildNumber = 155).hasNewerVersion("0.54.6"))
        assertTrue(UpdateResponse(version = "9.0.0", buildNumber = 154).hasNewerVersion("0.54.6"))
        assertFalse(UpdateResponse(version = "0.1", buildNumber = 156, build = 154).hasNewerVersion("0.54.6"))
    }
    @Test fun legacyVersionComparisonHandlesDifferentLengths() {
        assertTrue(UpdateResponse(version = "0.54.7").hasNewerVersion("0.54.6"))
        assertFalse(UpdateResponse(version = "0.54.6.0").hasNewerVersion("0.54.6"))
        assertFalse(UpdateResponse(version = "invalid").hasNewerVersion("0.54.6"))
        assertFalse(UpdateResponse(success = false, build = 999).hasNewerVersion("0.54.6"))
    }
    @Test fun apkVersionValidationMatchesAdvertisedVersionAndRejectsOldOrInvalidVersions() {
        validateUpdateVersion("0.54.4", "0.50.1", "0.54.4")
        validateUpdateVersion("0.54.4.0", "0.50.1", "0.54.4")
        assertFailsWith<IllegalStateException> { validateUpdateVersion("0.54.3", "0.50.1", "0.54.4") }
        assertFailsWith<IllegalStateException> { validateUpdateVersion("0.50.1", "0.50.1", "0.50.1") }
        assertFailsWith<IllegalStateException> { validateUpdateVersion("0.49.0", "0.50.1", "0.49.0") }
        assertFailsWith<IllegalStateException> { validateUpdateVersion("invalid", "0.50.1", "0.54.4") }
    }
    @Test fun architectureSelectionPreservesVerificationMetadata() {
        val arm = UpdateFileInfo(url = "https://example.org/arm.apk", size = 1234, sha256 = "hash")
        val response = UpdateResponse(files = mapOf("arm64-v8a" to arm, "universal" to UpdateFileInfo(url = "universal")))
        assertEquals(arm, response.selectedUpdateFile("arm64-v8a"))
        assertEquals("universal", response.selectedUpdateFile("x86_64")?.url)
    }
    @Test fun listMatchBeatsUniversalAndNeverChoosesWrongAbi() {
        val response = UpdateResponse(files = mapOf("universal" to UpdateFileInfo(url = "universal")),
            fileList = listOf(UpdateFileInfo(arch = "arm64-v8a", url = "arm")))
        assertEquals("arm", response.selectedUpdateFile("arm64-v8a")?.url)
        assertNull(UpdateResponse(fileList = listOf(UpdateFileInfo(arch = "x86_64", url = "x86"))).selectedUpdateFile("arm64-v8a"))
    }
    @Test fun blankUrlsDoNotPreventUniversalFallback() {
        assertEquals("universal", UpdateResponse(files = mapOf("arm64-v8a" to UpdateFileInfo(url = ""),
            "universal" to UpdateFileInfo(url = "universal"))).selectedUpdateFile("arm64-v8a")?.url)
    }
    @Test fun progressIsMeasuredAndUnknownLengthStaysIndeterminate() {
        assertNull(AppUpdateProgress(UpdatePhase.Downloading, 1024).fraction)
        assertEquals(0.5f, AppUpdateProgress(UpdatePhase.Downloading, 50, 100).fraction)
        assertEquals(1f, AppUpdateProgress(UpdatePhase.Downloading, 101, 100).fraction)
        assertNull(AppUpdateProgress(UpdatePhase.Downloading, 1, 0).fraction)
    }
}
