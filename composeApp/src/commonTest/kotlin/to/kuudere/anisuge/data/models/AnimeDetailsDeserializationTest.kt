package com.r3ap3redit.anisurgex.data.models

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

private val testJson = Json { ignoreUnknownKeys = true }

class AnimeDetailsDeserializationTest {
    @Test
    fun acceptsNullOptionalDetailsCollections() {
        val details = testJson.decodeFromString<AnimeDetails>(
            """
            {
              "anime_id": "overgeared-pxw2qn",
              "title": { "english": "Overgeared" },
              "tags": null,
              "synonyms": null,
              "genres": [],
              "studios": null
            }
            """.trimIndent(),
        )

        assertEquals("overgeared-pxw2qn", details.animeId)
        assertEquals(null, details.tags)
        assertEquals(null, details.synonyms)
    }
}
