package com.r3ap3redit.anisurgex.utils

import com.r3ap3redit.anisurgex.data.models.FontData

expect suspend fun downloadFontsAndGetDir(fonts: List<FontData>, onProgress: ((String) -> Unit)? = null): String?
