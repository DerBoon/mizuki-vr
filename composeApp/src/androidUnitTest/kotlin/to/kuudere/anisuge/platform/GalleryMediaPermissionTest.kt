package com.r3ap3redit.anisurgex.platform

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GalleryMediaPermissionTest {
    private fun access(sdk: Int, video: Boolean, vararg grants: String) =
        galleryMediaPermissionGranted(sdk, video) { it in grants }

    @Test fun legacyStoragePermissionRemainsRequiredOnAndroid8And9() {
        for (sdk in listOf(26, 28, 32)) {
            assertTrue(access(sdk, false, "android.permission.READ_EXTERNAL_STORAGE"))
            assertTrue(access(sdk, true, "android.permission.READ_EXTERNAL_STORAGE"))
            assertFalse(access(sdk, false))
        }
    }

    @Test fun separatePhotoAndVideoGrantsDoNotAuthorizeTheOtherCollection() {
        for (sdk in listOf(33, 34, 36)) {
            assertTrue(access(sdk, false, "android.permission.READ_MEDIA_IMAGES"))
            assertFalse(access(sdk, true, "android.permission.READ_MEDIA_IMAGES"))
            assertTrue(access(sdk, true, "android.permission.READ_MEDIA_VIDEO"))
            assertFalse(access(sdk, false, "android.permission.READ_MEDIA_VIDEO"))
        }
    }

    @Test fun partialAccessDoesNotPreventReselectionOrAskingForVideoAccess() {
        assertFalse(galleryMediaPermissionGranted(34, false, selectedAccessAllowed = false) {
            it == "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
        })
        assertFalse(galleryMediaPermissionGranted(34, true, selectedAccessAllowed = false) {
            it == "android.permission.READ_MEDIA_IMAGES"
        })
    }

    @Test fun selectedMediaIsUsableOnlyOnAndroid14AndLater() {
        val permission = "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
        assertFalse(access(33, false, permission))
        for (sdk in listOf(34, 36)) {
            assertTrue(access(sdk, false, permission))
            assertTrue(access(sdk, true, permission))
            assertFalse(access(sdk, false))
        }
    }
}
