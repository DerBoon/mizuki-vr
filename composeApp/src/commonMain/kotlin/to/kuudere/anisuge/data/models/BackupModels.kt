package com.r3ap3redit.anisurgex.data.models

import kotlinx.serialization.Serializable
import com.r3ap3redit.anisurgex.player.PlayerEnhancementSettings
import com.r3ap3redit.anisurgex.player.PlayerUtilitySettings
import com.r3ap3redit.anisurgex.extensions.ExtensionBackupConfig

@Serializable
data class AnisurgeBackup(
    val formatVersion: Int = 2,
    val createdAt: String,
    val appVersion: String,
    val settings: BackupSettings,
    val watchlist: List<WatchlistEntry>,
    val continueWatching: List<ContinueWatchingItem>,
    val extensions: ExtensionBackupConfig = ExtensionBackupConfig(),
)

@Serializable
data class BackupSettings(
    val autoPlay: Boolean,
    val autoNext: Boolean,
    val autoSkipIntro: Boolean,
    val autoSkipOutro: Boolean,
    val defaultDub: Boolean,
    val syncPercentage: Int,
    val subtitleSize: Int,
    val serverPriority: List<String>,
    val hiddenServerIds: List<String> = emptyList(),
    val serverLabelOverrides: Map<String, String> = emptyMap(),
    val notificationsEnabled: Boolean,
    val notificationsNewEpisode: Boolean,
    val notificationsAnnouncement: Boolean,
    val notificationReminderMinutes: Int = 0,
    val trackerAutoSync: Boolean = false,
    val floatingBottomNav: Boolean,
    val liquidGlassBottomNav: Boolean,
    /** Legacy: no longer used (superseded by [homeDesign]); kept so old backups still parse. */
    val expandedHeroCarousel: Boolean = false,
    val homeDesign: String = "classic",
    val quickActionMenu: Boolean,
    val appLocale: String,
    val preferRomajiTitles: Boolean,
    val showFullTitles: Boolean,
    val videoScaleMode: String,
    val themeId: String,
    val legacyScheduleUi: Boolean,
    val homeLayoutJson: String,
    val playerEnhancements: PlayerEnhancementSettings,
    val playerUtilities: PlayerUtilitySettings,
)

data class BackupRestoreResult(
    val settingsImported: Int,
    val watchlistImported: Int,
    val progressImported: Int,
    val skipped: Int,
    val failed: Int,
)
