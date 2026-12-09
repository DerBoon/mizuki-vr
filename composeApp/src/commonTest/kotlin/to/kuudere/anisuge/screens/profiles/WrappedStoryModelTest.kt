package com.r3ap3redit.anisurgex.screens.profiles

import com.r3ap3redit.anisurgex.data.models.ViewingInsightAnime
import com.r3ap3redit.anisurgex.data.models.ViewingInsightGenre
import com.r3ap3redit.anisurgex.data.models.ViewingInsightMonth
import com.r3ap3redit.anisurgex.data.models.ViewingInsights
import com.r3ap3redit.anisurgex.i18n.ViewingStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WrappedStoryModelTest {
    private val data = ViewingInsights(2026, 5400.0, 4, 2, "2026-09-01T00:00:00Z", emptyList(), emptyList(), emptyList(), 1)

    @Test fun emptyOrInvalidTimeNeverCreatesStatsOrExportSlides() {
        for (seconds in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(listOf(WrappedSlide.Intro), wrappedSlides(data.copy(watchSeconds = seconds)))
        }
    }

    @Test fun optionalSectionsRequireRecordedValues() {
        val slides = wrappedSlides(data.copy(completedSeries = 0))
        assertEquals(listOf(WrappedSlide.Intro, WrappedSlide.Time, WrappedSlide.Titles, WrappedSlide.Outro), slides)
        assertFalse(WrappedSlide.Completed in slides)
        assertFalse(WrappedSlide.Genres in slides)
        assertFalse(WrappedSlide.Top in slides)
    }

    @Test fun monthlyChartIncludesAllTwelveMonthsWithTruthfulZeros() {
        val months = wrappedMonths(data.copy(months = listOf(ViewingInsightMonth(2, 0.0), ViewingInsightMonth(7, 90.0), ViewingInsightMonth(13, 5000.0), ViewingInsightMonth(4, Double.NaN))))
        assertEquals(12, months.size)
        assertEquals(90.0, months[6])
        assertEquals(0.0, months[1])
        assertEquals(90.0, months.sum())
    }

    @Test fun personalRankingUsesMeasuredTimeAndFiltersInvalidRows() {
        val rows = listOf(
            ViewingInsightAnime("b", "Second", 600.0),
            ViewingInsightAnime("a", "First", 3600.0),
            ViewingInsightAnime("zero", "Not watched", 0.0),
            ViewingInsightAnime("bad", "Invalid", Double.NaN),
        )
        assertEquals(listOf("First", "Second"), wrappedAnime(data.copy(topAnime = rows)).map { it.title })
        val genres = listOf(ViewingInsightGenre("Drama", 3600.0), ViewingInsightGenre("Adventure", 4000.0))
        assertEquals(listOf(4000.0, 3600.0), wrappedGenres(data.copy(genres = genres)).map { it.watchSeconds })
    }

    @Test fun slideNavigationIsBoundedAndDoesNotWrapAtEnd() {
        assertEquals(0, wrappedNextIndex(0, -1, 8))
        assertEquals(7, wrappedNextIndex(7, 1, 8))
        assertEquals(3, wrappedNextIndex(2, 1, 8))
        assertEquals(0, wrappedNextIndex(0, -1, 0))
    }

    @Test fun textRecapDisclosesCoverageAndUtcWithoutInventedComparisons() {
        val text = wrappedRecapText(data, ViewingStrings())
        assertTrue(text.contains("1:30"))
        assertTrue(text.contains("Completed series: 1"))
        assertTrue(text.contains("2026-09-01"))
        assertTrue(text.contains("UTC"))
        assertFalse(text.contains("top 1%", ignoreCase = true))
        assertFalse(text.contains("percentile", ignoreCase = true))
    }

    @Test fun computeInsightsFromContinueWatchingCalculatesWatchtimeAndRanking() {
        val items = listOf(
            com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem(
                anime = com.r3ap3redit.anisurgex.data.models.AnimeItem(
                    animeId = "naruto",
                    title = com.r3ap3redit.anisurgex.data.models.AnimeTitle(english = "Naruto", romaji = "Naruto"),
                    genres = listOf("Action", "Adventure"),
                ),
                animeIdStr = "naruto",
                episodeId = "ep-1",
                progress = 1200.0,
                duration = 1440.0,
                updatedAt = "2026-05-15T10:00:00Z",
            ),
            com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem(
                anime = com.r3ap3redit.anisurgex.data.models.AnimeItem(
                    animeId = "naruto",
                    title = com.r3ap3redit.anisurgex.data.models.AnimeTitle(english = "Naruto", romaji = "Naruto"),
                    genres = listOf("Action", "Adventure"),
                ),
                animeIdStr = "naruto",
                episodeId = "ep-2",
                progress = 1400.0,
                duration = 1440.0,
                updatedAt = "2026-05-16T10:00:00Z",
            ),
            com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem(
                anime = com.r3ap3redit.anisurgex.data.models.AnimeItem(
                    animeId = "frieren",
                    title = com.r3ap3redit.anisurgex.data.models.AnimeTitle(english = "Frieren", romaji = "Sousou no Frieren"),
                    genres = listOf("Adventure", "Fantasy"),
                ),
                animeIdStr = "frieren",
                episodeId = "ep-1",
                progress = 1500.0,
                duration = 1500.0,
                updatedAt = "2026-06-01T12:00:00Z",
            ),
        )

        val insights = computeInsightsFromContinueWatching(2026, items, completedCount = 3)

        assertEquals(2026, insights.year)
        assertEquals(4100.0, insights.watchSeconds)
        assertEquals(3, insights.episodes)
        assertEquals(2, insights.anime)
        assertEquals(3, insights.completedSeries)

        // Naruto: 2600.0s, Frieren: 1500.0s -> Naruto #1, Frieren #2
        assertEquals(2, insights.topAnime.size)
        assertEquals("naruto", insights.topAnime[0].animeId)
        assertEquals(2600.0, insights.topAnime[0].watchSeconds)
        assertEquals("frieren", insights.topAnime[1].animeId)
        assertEquals(1500.0, insights.topAnime[1].watchSeconds)

        // Genres: Adventure gets 1300 (from Naruto) + 750 (from Frieren) = 2050s
        val adventure = insights.genres.first { it.name == "Adventure" }
        assertEquals(2050.0, adventure.watchSeconds)

        // Month 5 (May) should have 2600s, Month 6 (June) should have 1500s
        assertEquals(2600.0, insights.months[4].watchSeconds)
        assertEquals(1500.0, insights.months[5].watchSeconds)
    }

    @Test fun computeInsightsInfersPriorEpisodesAndCompletedWatchlistAndMergesServerStats() {
        val continueItems = listOf(
            com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem(
                anime = com.r3ap3redit.anisurgex.data.models.AnimeItem(
                    animeId = "aot",
                    title = com.r3ap3redit.anisurgex.data.models.AnimeTitle(english = "Attack on Titan", romaji = "Shingeki no Kyojin"),
                    genres = listOf("Action", "Drama"),
                ),
                animeIdStr = "aot",
                episodeId = "ep-12",
                progress = 1440.0,
                duration = 1440.0,
                updatedAt = "2025-11-10T12:00:00Z",
            ),
        )

        val completedEntries = listOf(
            com.r3ap3redit.anisurgex.data.models.WatchlistEntry(
                anime = com.r3ap3redit.anisurgex.data.models.AnimeItem(
                    animeId = "death-note",
                    title = com.r3ap3redit.anisurgex.data.models.AnimeTitle(english = "Death Note", romaji = "Death Note"),
                    genres = listOf("Mystery", "Psychological"),
                    episodes = 12,
                ),
                animeIdStr = "death-note",
                folder = "COMPLETED",
            ),
        )

        val serverStats = ViewingInsights(
            year = 2026,
            watchSeconds = 120.0,
            episodes = 1,
            anime = 1,
            coverageStartedAt = "2026-10-09T10:00:00Z",
            months = (1..12).map { ViewingInsightMonth(it, if (it == 10) 120.0 else 0.0) },
            genres = listOf(ViewingInsightGenre("Supernatural", 120.0)),
            topAnime = listOf(ViewingInsightAnime("jjk", "Jujutsu Kaisen", 120.0)),
            completedSeries = 0,
        )

        val insights = computeInsightsFromContinueWatching(
            year = 2026,
            items = continueItems,
            completedEntries = completedEntries,
            completedTotal = 1,
            serverStats = serverStats,
        )

        assertEquals(34680.0, insights.watchSeconds)
        assertEquals(25, insights.episodes)
        assertEquals(3, insights.anime)
        assertEquals(1, insights.completedSeries)

        val titles = insights.topAnime.map { it.animeId }
        assertTrue(titles.contains("aot"))
        assertTrue(titles.contains("death-note"))
        assertTrue(titles.contains("jjk"))
    }
}

