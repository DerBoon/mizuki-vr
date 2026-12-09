package com.r3ap3redit.anisurgex.data.models

import kotlinx.serialization.Serializable

@Serializable
data class BffPfpUploadResponse(
    val url: String = "",
    val user: BffPublicUser? = null,
)
