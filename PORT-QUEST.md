# Mizuki VR (Meta Quest 3 port)

Private experimental port of Mizuki for Meta Quest 3.

- Source imported from `DerBoon/App-main`, branch `pr/cast-and-external-player`, commit `e78c36e`.
- Goal: Mizuki as an immersive passthrough app – browse UI as a panel, video + subtitles
  in a smaller panel that lazily follows the head (no hard head-lock).
- CI: `.github/workflows/quest-apk.yml` builds an arm64 debug APK on every push to `main`
  and publishes it as the rolling release `quest-latest`.

## Status

1. ✅ Import + CI build.
2. ✅ `quest` product flavor: package `com.r3ap3redit.mizuki.quest`, label "Mizuki VR", no Firebase.
3. ✅ Slim down the player in the quest flavor – disabled via a build flag
   (e.g. `BuildConfig.IS_QUEST` / platform flag), not deleted, so upstream merges stay easy:
   - **Cast:** hide cast button/menu (`PlayerControls`, `SettingsOverlay`, `WatchScreen`),
     skip `CastManager` init in `AnisurgeApplication`, Cast libraries stay in the APK for now
     (moving them out would mean splitting androidMain – not worth the merge pain).
   - **Brightness:** swipe gesture for screen brightness disabled in `PlayerControls`
     (no effect on Quest). The video-filter brightness in Player enhancements stays.
   - **External players:** hide settings section (`ExternalPlayerPreferences`, `SettingsScreen`),
     hint (`ExternalPlayerHint`) and watch-screen hand-off (`WatchExternalPlayer`);
     always use the built-in player; `ExternalPlaybackService` removed via
     `src/androidQuestMain/AndroidManifest.xml`.
   - Flag: `isQuestBuild` (common `expect`, Android reads manifest meta-data `QUEST_BUILD`).
4. Meta Spatial SDK: passthrough, Mizuki UI as panel, lazy-follow player panel with subtitles.
