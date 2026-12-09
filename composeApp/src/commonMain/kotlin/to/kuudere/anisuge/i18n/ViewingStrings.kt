package com.r3ap3redit.anisurgex.i18n

/** Runtime-localizable copy for profile-scoped viewing features. Other locales inherit English. */
open class ViewingStrings {
    open val viewingFeatures: String = "Viewing features"
    open val offlineViewing: String = "Offline: downloaded episodes only. Online libraries and viewing insights are unavailable."
    open val familyProfiles: String = "Family profiles"
    open val chooseProfile: String = "Choose a profile"
    open val manageProfiles: String = "Manage profiles"
    open val familyDescription: String = "Each profile has its own watchlist, history, and recommendations. Profile restrictions apply inside Mizuki, not across the device."
    open val whoIsWatching: String = "Who's watching?"
    open val profilePickerDescription: String = "Your next episode. Your own space."
    open val profilePickerPrivacy: String = "Separate histories and recommendations for everyone."
    open val profileCurrent: String = "Watching now"
    open val profilePinProtected: String = "PIN protected"
    open val profileEnterPin: (String) -> String = { name -> "Enter the PIN for $name" }
    open val profilePinHint: String = "This profile is protected. Enter its 4–8 digit PIN to continue."
    open val profileOpening: (String) -> String = { name -> "Opening $name…" }
    open val profileLimit: String = "You can create up to 6 profiles."
    open val profileManageHint: String = "Use the primary profile to add profiles or change family settings."
    open val setupFamily: String = "Set up family profiles"
    open val parentPin: String = "Parent PIN"
    open val profilePin: String = "Profile PIN"
    open val confirmPin: String = "Confirm PIN"
    open val pinMismatch: String = "The PINs do not match."
    open val pinRequirements: String = "Use 4–8 digits."
    open val profileName: String = "Profile name"
    open val childProfile: String = "Child profile"
    open val maxAgeRating: String = "Maximum age rating"
    open val blockUnrated: String = "Block unrated titles"
    open val blockUnratedDescription: String = "Titles without a verified age rating cannot be opened on this profile."
    open val unrated: String = "Unrated"
    open val ageRating: (Int) -> String = { age -> if (age == 0) "All ages" else "$age+" }
    open val primaryProfile: String = "Primary profile"
    open val profileStandard: String = "Standard profile"
    open val addProfile: String = "Add profile"
    open val editProfile: String = "Edit profile"
    open val deleteProfile: String = "Delete profile"
    open val deleteProfileConfirmation: (String) -> String = { name -> "Delete \"$name\" and its profile data? This cannot be undone." }
    open val switchProfile: String = "Switch profile"
    open val profileLocked: String = "This profile is locked."
    open val profileUnavailable: String = "Select an unlocked viewing profile"
    open val profileUnavailableDescription: String = "Your profile could not be verified. Retry before accessing your library or playback."
    open val contentRestricted: String = "This title is not available on this profile."
    open val primaryOnly: String = "Switch to the primary profile to use this feature."
    open val profileFeaturesRestricted: String = "Account settings, shared downloads, and community features are only available on the primary profile."
    open val loading: String = "Loading…"
    open val save: String = "Save"
    open val cancel: String = "Cancel"
    open val close: String = "Close"
    open val retry: String = "Retry"
    open val signInAgain: String = "Sign in again"
    open val done: String = "Done"
    open val delete: String = "Delete"
    open val edit: String = "Edit"
    open val back: String = "Back"
    open val error: String = "Something went wrong"
    open val featureUnavailable: String = "This feature is currently unavailable. Please try again."
    open val collections: String = "Collections"
    open val collectionsDescription: String = "Your own ordered lists, separate from watchlist statuses. Collections are private until you create a share link."
    open val newCollection: String = "New collection"
    open val editCollection: String = "Edit collection"
    open val collectionName: String = "Collection name"
    open val collectionDescription: String = "Description"
    open val collectionCover: String = "Cover image URL"
    open val collectionCoverHint: String = "Optional public HTTP or HTTPS image URL. Leave blank to use the first title's poster."
    open val collectionTags: String = "Tags"
    open val collectionTagsHint: String = "Separate tags with commas."
    open val collectionItemTags: String = "Title tags"
    open val collectionNameRequired: String = "Enter a collection name."
    open val collectionInvalidCover: String = "Use a public HTTP or HTTPS image URL, not a file or local address."
    open val collectionInvalidTags: String = "Use up to 20 tags, each no longer than 32 characters."
    open val collectionEmpty: String = "No collections yet"
    open val collectionEmptyDescription: String = "Create a collection, then add anime from Home or your watchlist."
    open val collectionItemsEmpty: String = "Add your first title to this collection."
    open val collectionItemCount: (Int) -> String = { count -> if (count == 1) "1 title" else "$count titles" }
    open val collectionDeleteTitle: String = "Delete collection?"
    open val collectionDeleteConfirmation: (String) -> String = { name -> "Delete \"$name\"? Your watchlist statuses and viewing progress will not change." }
    open val collectionRemoveTitle: (String) -> String = { title -> "Remove \"$title\" from this collection?" }
    open val addToCollection: String = "Add to collection"
    open val addTitleToCollection: (String) -> String = { title -> "Add \"$title\" to a collection" }
    open val chooseCollection: String = "Choose a collection"
    open val addAnime: String = "Add anime"
    open val add: String = "Add"
    open val added: String = "Added"
    open val alreadyInCollection: String = "Already in collection"
    open val collectionAdded: (String) -> String = { title -> "\"$title\" was added." }
    open val addFromLibrary: String = "Add from Home or watchlist"
    open val searchCollectionCandidates: String = "Search available titles"
    open val noCollectionCandidates: String = "No titles available. Add anime from a Home or watchlist card."
    open val moveUp: String = "Move up"
    open val moveDown: String = "Move down"
    open val moveTitleUp: (String) -> String = { title -> "Move \"$title\" up" }
    open val moveTitleDown: (String) -> String = { title -> "Move \"$title\" down" }
    open val remove: String = "Remove"
    open val privateCollection: String = "Private collection"
    open val sharedCollection: String = "Anyone with the link can view this collection."
    open val createShareLink: String = "Create share link"
    open val shareCollectionTitle: String = "Create a read-only share link?"
    open val shareCollectionDescription: String = "Anyone you give the link to can see this collection's name, cover, tags, and titles. Nothing is posted automatically. You can revoke the link at any time."
    open val copyShareLink: String = "Copy link"
    open val shareLinkCopied: String = "Link copied"
    open val revokeShareLink: String = "Revoke link"
    open val shareLinkRevoked: String = "Link revoked. The collection is private again."
    open val childSharingUnavailable: String = "Sharing is not available on child profiles."
    open val collectionLoadFailed: String = "Could not load collections. Retry to refresh them."
    open val collectionSaveFailed: String = "Could not save this collection. Your changes were not applied."
    open val collectionDeleteFailed: String = "Could not delete this collection."
    open val collectionItemFailed: String = "Could not update the collection's titles."
    open val collectionOrderFailed: String = "Could not save the order. Refresh the collection and try again."
    open val collectionShareFailed: String = "Could not update the share link."
    open val clipboardFailed: String = "Could not copy the link. Try again."
    open val collectionConflict: String = "This collection changed on another device. Refresh it before editing again."
    open val discovery: String = "Discovery"
    open val discoveryDescription: String = "Recommendations combine up to three distinct recent or saved titles. Your choices apply across Home layouts and sync to this profile."
    open val recommendations: String = "Recommended for you"
    open val hideCompleted: String = "Hide completed anime"
    open val hideCompletedDescription: String = "Hide completed watchlist titles from Home discovery shelves, not from your library or continue watching."
    open val notInterested: String = "Not interested"
    open val dismissRecommendation: (String) -> String = { title -> "Not interested in \"$title\"" }
    open val becauseOf: (String) -> String = { titles -> "Because of $titles" }
    open val recommendationSeeds: String = "Based on your recent and saved titles"
    open val noRecommendationSeeds: String = "Watch something or save titles as Watching or Completed to get recommendations."
    open val noRecommendations: String = "No recommendations match your current preferences. You can restore dismissed titles below."
    open val manageDismissals: String = "Manage dismissed titles"
    open val noDismissals: String = "You have not dismissed any titles."
    open val restore: String = "Restore"
    open val restoreAll: String = "Restore all"
    open val restoreTitle: (String) -> String = { title -> "Restore \"$title\"" }
    open val dismissedTitle: (String) -> String = { title -> "Hidden \"$title\" from discovery." }
    open val undo: String = "Undo"
    open val discoveryPreferencesLoading: String = "Loading this profile's discovery preferences…"
    open val discoveryPreferencesLoadFailed: String = "Could not load discovery preferences. Retry to show this profile's recommendations."
    open val discoveryPreferencesSaveFailed: String = "Could not save discovery preferences. The previous choices have been restored."
    open val discoveryLibraryLoadFailed: String = "Could not load your library for completed-title filtering and recommendation seeds."
    open val discoveryRecommendationsFailed: String = "Some recommendations could not be loaded. Retry to refresh them."
    open val discoveryDismissalLimit: String = "Your dismissed-title list is full. Restore a title before dismissing another."
    open val discoverySaving: String = "Saving preferences…"
    open val watchlistLoadFailed: String = "Could not load your watchlist."
    open val watchlistUpdateFailed: String = "Could not update your watchlist."
    open val viewingInsights: String = "Viewing insights"
    open val wrappedTitle: String = "Mizuki Wrapped"
    open val wrappedSubtitle: String = "A little look back at your anime journey."
    open val wrappedYourYear: (String) -> String = { name -> if (name.isBlank()) "Your year in anime" else "$name's year in anime" }
    open val wrappedMeasured: String = "Measured playback. Never estimated."
    open val wrappedTapHint: String = "Tap to advance · Hold to pause"
    open val wrappedLabel: String = "Wrapped"
    open val wrappedRecordedViewing: String = "Your recorded viewing"
    open val wrappedTimeUnit: String = "h:mm"
    open val wrappedCoverageUnknown: String = "Recording start unavailable"
    open val wrappedGenreOverlap: String = "Genre times can overlap."
    open val wrappedPrevious: String = "Previous story"
    open val wrappedNext: String = "Next story"
    open val wrappedPause: String = "Pause story"
    open val wrappedResume: String = "Resume story"
    open val wrappedReplay: String = "Replay Wrapped"
    open val wrappedSaveSucceeded: String = "Recap card saved"
    open val wrappedAccessExpired: String = "This recap is no longer available."
    open val wrappedCardDescription: String = "Preview of your recap card"
    open val wrappedTimeHeadline: String = "You spent"
    open val wrappedTimeSubline: String = "lost in anime worlds this year."
    open val wrappedTimeSuffix: String = "hours"
    open val wrappedTimeMinutes: String = "minutes"
    open val wrappedCompletedHeadline: String = "You didn't just watch —\nyou finished."
    open val wrappedCompletedSubline: (Int) -> String = { n -> if (n == 1) "series completed from start to end." else "series completed from start to end." }
    open val wrappedTitlesHeadline: String = "You explored"
    open val wrappedTitlesSubline: String = "different worlds."
    open val wrappedTitlesEpisodesLine: (Int) -> String = { n -> "across $n episodes" }
    open val wrappedMonthsHeadline: (String) -> String = { month -> "$month was\nyour anime season." }
    open val wrappedMonthsFallback: String = "Your year had\na rhythm."
    open val wrappedGenresHeadline: (String) -> String = { genre -> "You're a\n$genre\nsoul." }
    open val wrappedGenresFallback: String = "Your kind of story."
    open val wrappedGenresAlso: String = "You also loved"
    open val wrappedTopHeadline: String = "Your anime\nof the year."
    open val wrappedTopSubline: String = "You kept coming back to this one."
    open val wrappedTopAlsoWatched: String = "You also loved"
    open val wrappedOutroHeadline: String = "That was your\n2026."
    open val wrappedPreviewHint: String = "Preview your card before saving it. Nothing is posted automatically."
    open val wrappedPreparing: String = "Finding your story…"
    open val wrappedEmptyHeadline: String = "Your story is still beginning."
    open val wrappedEmptyDescription: String = "No playback sessions have been recorded for this year on this profile yet. Your saved episode position is not counted as time watched."
    open val wrappedRecordingHint: String = "Play an online episode in Mizuki's native player while insights are enabled, then refresh. Cast, iframe, and offline playback are not recorded."
    open val wrappedUnavailableHeadline: String = "Your recap isn't ready."
    open val wrappedUploading: String = "Sending measured viewing to the server…"
    open val wrappedUploadFailed: (String) -> String = { code -> "The last viewing upload could not be confirmed ($code). Refresh to check saved totals. If this continues, check the connection or server error before playing again." }
    open val wrappedUploadNotAccepted: String = "The server received the last upload but added no new sessions. It may have already received those events or rejected an overlapping interval."
    open val wrappedUploadAccepted: String = "The server accepted measured viewing. Refresh to load the latest totals."
    open val wrappedDistinctTitlesNote: String = "Distinct episodes and anime with recorded playback, not completion counts."
    open val wrappedPersonalRank: String = "Your most watched"
    open val wrappedStep: (Int, Int) -> String = { current, total -> "Story $current of $total" }
    open val wrappedMonthlyPeak: (String, String) -> String = { month, time -> "$month · $time (h:mm)" }
    open val wrappedRecordedSeconds: (Int) -> String = { seconds -> "$seconds seconds recorded" }
    open val wrappedPlay: String = "Play Wrapped"
    open val wrappedSaveCard: String = "Save recap card"
    open val wrappedSaveFailed: String = "Could not save the recap card."
    open val wrappedShareOfTime: (Int) -> String = { percent -> "$percent% of your time" }
    open val insightsDescription: String = "Measured time spent playing, not the furthest point reached in an episode. Pauses, buffering, and seeks do not add viewing time."
    open val completedSeries: String = "Completed series"
    open val insightsTermsTitle: String = "About your viewing data"
    open val insightsTerm: (String, String) -> String = { start, end -> "Recording period: $start to $end (UTC)" }
    open val insightsCompletionNote: String = "Completed series includes titles marked complete during this period with recorded playback. Previously completed titles are not estimated."
    open val recapPrivacy: String = "Save or copy your recap only when you choose. Nothing is posted automatically."
    open val insightsCopyFailed: String = "Could not copy the recap. Please try again."
    open val monthlyViewingLabel: (Int) -> String = { month -> listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").getOrElse(month - 1) { month.toString() } }
    open val insightsDisabled: String = "Viewing insights are disabled by this server."
    open val viewingYear: String = "Viewing year"
    open val previousYear: String = "Previous year"
    open val nextYear: String = "Next year"
    open val watchedTime: String = "Time watched (h:mm)"
    open val episodesWatched: String = "Episodes watched"
    open val animeWatched: String = "Anime watched"
    open val monthlyViewing: String = "Monthly viewing"
    open val monthlyViewingPeak: (String) -> String = { time -> "Busiest month: $time" }
    open val favoriteGenres: String = "Most watched genres"
    open val topAnime: String = "Most watched anime"
    open val coverageSince: (String) -> String = { date -> "Recording since $date" }
    open val noViewingInsights: String = "No recorded viewing in this year yet."
    open val utcReporting: String = "Dates and monthly totals use UTC. Earlier viewing time is not estimated."
    open val shareRecap: String = "Copy recap"
    open val recapCopied: String = "Recap copied"
    open val handoffAction: String = "Continue on another device"
    open val handoffTitle: String = "Send playback"
    open val handoffDeviceHint: String = "Pick a device signed in to this account to continue playback there."
    open val handoffSameProfileHint: String = "Open Mizuki on the other device with the same viewing profile."
    open val handoffNoDevices: String = "No available devices on this profile."
    open val handoffSend: String = "Send"
    open val handoffContinueOnTv: String = "Continue on my TV"
    open val handoffSendToDesktop: String = "Send to desktop"
    open val handoffSending: String = "Sending playback…"
    open val handoffSentTo: (String) -> String = { "Sent to $it" }
    open val handoffConfirmOnDevice: String = "Accept the request on your other device to continue. Playback here is unchanged."
    open val handoffDevicesLoadFailed: String = "Could not load your devices. Check your connection and try again."
    open val handoffExpired: String = "This request expired. Send playback again from your other device."
    open val handoffNoLongerAvailable: String = "This request is no longer available. Send playback again from your other device."
    open val handoffPositionUnavailable: String = "Wait until playback is ready, then reopen this window to send your current position."
    open val handoffSendExpired: String = "This request expired. Close this window and send playback again."
    open val handoffReceiving: String = "Checking playback…"
    open val handoffReceiveFailed: String = "Could not continue playback. Try again before the request expires."
    open val handoffResumeAt: (String) -> String = { "Continue from $it" }
    open val handoffExpiresIn: (String) -> String = { "Request expires in $it" }
    open val handoffDeviceTv: String = "TV"
    open val handoffDeviceDesktop: String = "Desktop"
    open val handoffDevicePhone: String = "Phone"
    open val handoffDeviceTablet: String = "Tablet"
    open val handoffDeviceOther: String = "Device"
    open val handoffSent: String = "Playback sent"
    open val handoffUnavailable: String = "Only online catalog playback can be sent to another device."
    open val handoffFailed: String = "Could not send playback"
    open val handoffIncoming: String = "Continue watching here?"
    open val handoffIncomingDescription: (String, String) -> String = { title, episode -> "Continue $title, episode $episode, on this device?" }
    open val handoffAccept: String = "Continue here"
    open val handoffDecline: String = "Not now"
    open val viewingError: String = "Viewing features are unavailable. Try again."
    open val viewingRetry: String = "Retry"
    open val viewingCancel: String = "Cancel"
    open val viewingClose: String = "Close"
    fun copy(
        wrappedLabel: String = this.wrappedLabel,
        wrappedRecordedViewing: String = this.wrappedRecordedViewing,
        watchedTime: String = this.watchedTime,
        completedSeries: String = this.completedSeries,
        episodesWatched: String = this.episodesWatched,
        animeWatched: String = this.animeWatched,
        monthlyViewing: String = this.monthlyViewing,
        topAnime: String = this.topAnime,
        favoriteGenres: String = this.favoriteGenres,
        wrappedGenreOverlap: String = this.wrappedGenreOverlap,
        wrappedMeasured: String = this.wrappedMeasured,
        coverageSince: (String) -> String = this.coverageSince,
        utcReporting: String = this.utcReporting,
        monthlyViewingLabel: (Int) -> String = this.monthlyViewingLabel,
        wrappedTitle: String = this.wrappedTitle,
        wrappedSubtitle: String = this.wrappedSubtitle,
        wrappedYourYear: (String) -> String = this.wrappedYourYear,
        wrappedTimeUnit: String = this.wrappedTimeUnit,
        wrappedCoverageUnknown: String = this.wrappedCoverageUnknown,
        wrappedPrevious: String = this.wrappedPrevious,
        wrappedNext: String = this.wrappedNext,
        wrappedPause: String = this.wrappedPause,
        wrappedResume: String = this.wrappedResume,
        wrappedReplay: String = this.wrappedReplay,
        wrappedSaveSucceeded: String = this.wrappedSaveSucceeded,
        wrappedAccessExpired: String = this.wrappedAccessExpired,
        wrappedCardDescription: String = this.wrappedCardDescription,
        wrappedTimeHeadline: String = this.wrappedTimeHeadline,
        wrappedTimeSubline: String = this.wrappedTimeSubline,
        wrappedTimeSuffix: String = this.wrappedTimeSuffix,
        wrappedTimeMinutes: String = this.wrappedTimeMinutes,
        wrappedCompletedHeadline: String = this.wrappedCompletedHeadline,
        wrappedCompletedSubline: (Int) -> String = this.wrappedCompletedSubline,
        wrappedTitlesHeadline: String = this.wrappedTitlesHeadline,
        wrappedTitlesSubline: String = this.wrappedTitlesSubline,
        wrappedTitlesEpisodesLine: (Int) -> String = this.wrappedTitlesEpisodesLine,
        wrappedMonthsHeadline: (String) -> String = this.wrappedMonthsHeadline,
        wrappedMonthsFallback: String = this.wrappedMonthsFallback,
        wrappedGenresHeadline: (String) -> String = this.wrappedGenresHeadline,
        wrappedGenresFallback: String = this.wrappedGenresFallback,
        wrappedGenresAlso: String = this.wrappedGenresAlso,
        wrappedTopHeadline: String = this.wrappedTopHeadline,
        wrappedTopSubline: String = this.wrappedTopSubline,
        wrappedTopAlsoWatched: String = this.wrappedTopAlsoWatched,
        wrappedOutroHeadline: String = this.wrappedOutroHeadline,
        wrappedPreviewHint: String = this.wrappedPreviewHint,
        wrappedPreparing: String = this.wrappedPreparing,
        wrappedEmptyHeadline: String = this.wrappedEmptyHeadline,
        wrappedEmptyDescription: String = this.wrappedEmptyDescription,
        wrappedRecordingHint: String = this.wrappedRecordingHint,
        wrappedUnavailableHeadline: String = this.wrappedUnavailableHeadline,
        wrappedUploading: String = this.wrappedUploading,
        wrappedUploadFailed: (String) -> String = this.wrappedUploadFailed,
        wrappedUploadNotAccepted: String = this.wrappedUploadNotAccepted,
        wrappedUploadAccepted: String = this.wrappedUploadAccepted,
        wrappedDistinctTitlesNote: String = this.wrappedDistinctTitlesNote,
        wrappedPersonalRank: String = this.wrappedPersonalRank,
        wrappedStep: (Int, Int) -> String = this.wrappedStep,
        wrappedMonthlyPeak: (String, String) -> String = this.wrappedMonthlyPeak,
        wrappedRecordedSeconds: (Int) -> String = this.wrappedRecordedSeconds,
        wrappedPlay: String = this.wrappedPlay,
        wrappedSaveCard: String = this.wrappedSaveCard,
        wrappedSaveFailed: String = this.wrappedSaveFailed,
        wrappedShareOfTime: (Int) -> String = this.wrappedShareOfTime,
    ): ViewingStrings = DelegatedViewingStrings(
        wrappedLabel = wrappedLabel,
        wrappedRecordedViewing = wrappedRecordedViewing,
        watchedTime = watchedTime,
        completedSeries = completedSeries,
        episodesWatched = episodesWatched,
        animeWatched = animeWatched,
        monthlyViewing = monthlyViewing,
        topAnime = topAnime,
        favoriteGenres = favoriteGenres,
        wrappedGenreOverlap = wrappedGenreOverlap,
        wrappedMeasured = wrappedMeasured,
        coverageSince = coverageSince,
        utcReporting = utcReporting,
        monthlyViewingLabel = monthlyViewingLabel,
        wrappedTitle = wrappedTitle,
        wrappedSubtitle = wrappedSubtitle,
        wrappedYourYear = wrappedYourYear,
        wrappedTimeUnit = wrappedTimeUnit,
        wrappedCoverageUnknown = wrappedCoverageUnknown,
        wrappedPrevious = wrappedPrevious,
        wrappedNext = wrappedNext,
        wrappedPause = wrappedPause,
        wrappedResume = wrappedResume,
        wrappedReplay = wrappedReplay,
        wrappedSaveSucceeded = wrappedSaveSucceeded,
        wrappedAccessExpired = wrappedAccessExpired,
        wrappedCardDescription = wrappedCardDescription,
        wrappedTimeHeadline = wrappedTimeHeadline,
        wrappedTimeSubline = wrappedTimeSubline,
        wrappedTimeSuffix = wrappedTimeSuffix,
        wrappedTimeMinutes = wrappedTimeMinutes,
        wrappedCompletedHeadline = wrappedCompletedHeadline,
        wrappedCompletedSubline = wrappedCompletedSubline,
        wrappedTitlesHeadline = wrappedTitlesHeadline,
        wrappedTitlesSubline = wrappedTitlesSubline,
        wrappedTitlesEpisodesLine = wrappedTitlesEpisodesLine,
        wrappedMonthsHeadline = wrappedMonthsHeadline,
        wrappedMonthsFallback = wrappedMonthsFallback,
        wrappedGenresHeadline = wrappedGenresHeadline,
        wrappedGenresFallback = wrappedGenresFallback,
        wrappedGenresAlso = wrappedGenresAlso,
        wrappedTopHeadline = wrappedTopHeadline,
        wrappedTopSubline = wrappedTopSubline,
        wrappedTopAlsoWatched = wrappedTopAlsoWatched,
        wrappedOutroHeadline = wrappedOutroHeadline,
        wrappedPreviewHint = wrappedPreviewHint,
        wrappedPreparing = wrappedPreparing,
        wrappedEmptyHeadline = wrappedEmptyHeadline,
        wrappedEmptyDescription = wrappedEmptyDescription,
        wrappedRecordingHint = wrappedRecordingHint,
        wrappedUnavailableHeadline = wrappedUnavailableHeadline,
        wrappedUploading = wrappedUploading,
        wrappedUploadFailed = wrappedUploadFailed,
        wrappedUploadNotAccepted = wrappedUploadNotAccepted,
        wrappedUploadAccepted = wrappedUploadAccepted,
        wrappedDistinctTitlesNote = wrappedDistinctTitlesNote,
        wrappedPersonalRank = wrappedPersonalRank,
        wrappedStep = wrappedStep,
        wrappedMonthlyPeak = wrappedMonthlyPeak,
        wrappedRecordedSeconds = wrappedRecordedSeconds,
        wrappedPlay = wrappedPlay,
        wrappedSaveCard = wrappedSaveCard,
        wrappedSaveFailed = wrappedSaveFailed,
        wrappedShareOfTime = wrappedShareOfTime,
    )
}

private class DelegatedViewingStrings(
    override val wrappedLabel: String,
    override val wrappedRecordedViewing: String,
    override val watchedTime: String,
    override val completedSeries: String,
    override val episodesWatched: String,
    override val animeWatched: String,
    override val monthlyViewing: String,
    override val topAnime: String,
    override val favoriteGenres: String,
    override val wrappedGenreOverlap: String,
    override val wrappedMeasured: String,
    override val coverageSince: (String) -> String,
    override val utcReporting: String,
    override val monthlyViewingLabel: (Int) -> String,
    override val wrappedTitle: String,
    override val wrappedSubtitle: String,
    override val wrappedYourYear: (String) -> String,
    override val wrappedTimeUnit: String,
    override val wrappedCoverageUnknown: String,
    override val wrappedPrevious: String,
    override val wrappedNext: String,
    override val wrappedPause: String,
    override val wrappedResume: String,
    override val wrappedReplay: String,
    override val wrappedSaveSucceeded: String,
    override val wrappedAccessExpired: String,
    override val wrappedCardDescription: String,
    override val wrappedTimeHeadline: String,
    override val wrappedTimeSubline: String,
    override val wrappedTimeSuffix: String,
    override val wrappedTimeMinutes: String,
    override val wrappedCompletedHeadline: String,
    override val wrappedCompletedSubline: (Int) -> String,
    override val wrappedTitlesHeadline: String,
    override val wrappedTitlesSubline: String,
    override val wrappedTitlesEpisodesLine: (Int) -> String,
    override val wrappedMonthsHeadline: (String) -> String,
    override val wrappedMonthsFallback: String,
    override val wrappedGenresHeadline: (String) -> String,
    override val wrappedGenresFallback: String,
    override val wrappedGenresAlso: String,
    override val wrappedTopHeadline: String,
    override val wrappedTopSubline: String,
    override val wrappedTopAlsoWatched: String,
    override val wrappedOutroHeadline: String,
    override val wrappedPreviewHint: String,
    override val wrappedPreparing: String,
    override val wrappedEmptyHeadline: String,
    override val wrappedEmptyDescription: String,
    override val wrappedRecordingHint: String,
    override val wrappedUnavailableHeadline: String,
    override val wrappedUploading: String,
    override val wrappedUploadFailed: (String) -> String,
    override val wrappedUploadNotAccepted: String,
    override val wrappedUploadAccepted: String,
    override val wrappedDistinctTitlesNote: String,
    override val wrappedPersonalRank: String,
    override val wrappedStep: (Int, Int) -> String,
    override val wrappedMonthlyPeak: (String, String) -> String,
    override val wrappedRecordedSeconds: (Int) -> String,
    override val wrappedPlay: String,
    override val wrappedSaveCard: String,
    override val wrappedSaveFailed: String,
    override val wrappedShareOfTime: (Int) -> String,
) : ViewingStrings()

