package com.r3ap3redit.anisurgex.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import com.r3ap3redit.anisurgex.data.models.AnimeDetails
import com.r3ap3redit.anisurgex.data.models.AnimeItem
import com.r3ap3redit.anisurgex.data.models.AnimeTitle
import com.r3ap3redit.anisurgex.data.models.ContinueWatchingItem
import com.r3ap3redit.anisurgex.data.models.RecommendationItem
import com.r3ap3redit.anisurgex.data.models.ScheduleAnime

val LocalPreferRomajiAnimeTitles = compositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun AnimeTitle.resolveDisplayTitle(): String =
    displayTitle(preferRomajiTitles = LocalPreferRomajiAnimeTitles.current)

@Composable
@ReadOnlyComposable
fun AnimeItem.resolveDisplayTitle(): String = title.resolveDisplayTitle()

@Composable
@ReadOnlyComposable
fun AnimeDetails.resolveDisplayTitle(): String = title.resolveDisplayTitle()

@Composable
@ReadOnlyComposable
fun ContinueWatchingItem.resolveDisplayTitle(): String = anime.resolveDisplayTitle()

@Composable
@ReadOnlyComposable
fun ScheduleAnime.resolveDisplayTitle(): String = title.resolveDisplayTitle()

@Composable
@ReadOnlyComposable
fun RecommendationItem.resolveDisplayTitle(): String = title.resolveDisplayTitle()
