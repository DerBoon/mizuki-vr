package com.r3ap3redit.anisurgex.screens.schedule

import com.r3ap3redit.anisurgex.data.models.ScheduleApiResponse
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

class ScheduleDeserializeTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun deserializesLiveShape() {
        // minimal shape matching API
        val sample = """
        {
          "month": 8,
          "timezone": "UTC",
          "year": 2026,
          "schedule": [
            {
              "date": "2026-08-11",
              "day": "Tuesday",
              "episodes": [
                {
                  "anime_id": "test-anime",
                  "title": {"english": "Test", "native": "", "romaji": "Test", "user_preferred": ""},
                  "cover_image": {"color": "", "extra_large": "", "large": "https://x", "medium": "https://x"},
                  "banner_image": "",
                  "description": "d",
                  "format": "TV",
                  "status": "RELEASING",
                  "genres": ["Action"],
                  "season": "summer",
                  "season_year": 2026,
                  "subbed": 0,
                  "dubbed": 0,
                  "average_score": 0,
                  "popularity": 0,
                  "route": "test",
                  "mal_id": 1,
                  "anilist_id": 0,
                  "air_type": "raw",
                  "episode_number": 1,
                  "episodes_total": 12,
                  "delayed_from": "0001-01-01T00:00:00Z",
                  "delayed_until": "0001-01-01T00:00:00Z",
                  "airing_status": "aired",
                  "episode_date": "2026-08-11T11:00:00Z"
                }
              ]
            }
          ]
        }
        """.trimIndent()
        val resp = json.decodeFromString(ScheduleApiResponse.serializer(), sample)
        assertEquals(1, resp.schedule.size)
        assertEquals("2026-08-11", resp.schedule[0].date)
        assertEquals(1, resp.schedule[0].episodes.size)
        assertEquals(0, resp.schedule[0].episodes[0].anilistId)
        assertEquals("test-anime", resp.schedule[0].episodes[0].animeId)
    }
}
