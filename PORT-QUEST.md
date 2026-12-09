# Mizuki VR (Meta Quest 3 port)

Private experimental port of Mizuki for Meta Quest 3.

- Source imported from `DerBoon/App-main`, branch `pr/cast-and-external-player`, commit `e78c36e`.
- Goal: Mizuki as an immersive passthrough app – browse UI as a panel, video + subtitles
  in a smaller panel that lazily follows the head (no hard head-lock).
- CI: `.github/workflows/quest-apk.yml` builds an arm64 debug APK on every push to `main`
  and publishes it as the rolling release `quest-latest`.

## Status

1. Import + CI build of the unchanged phone app (test on Quest as a 2D window).
2. `quest` product flavor (own applicationId suffix, arm64 only, no Firebase).
3. Slim down the player in the quest flavor – disabled via a build flag
   (e.g. `BuildConfig.IS_QUEST` / platform flag), not deleted, so upstream merges stay easy:
   - **Cast:** hide cast button/menu (`PlayerControls`, `SettingsOverlay`, `WatchScreen`),
     skip `CastManager` init in `AnisurgeApplication`, move `play-services-cast-framework` +
     `mediarouter` to phone/tv-only dependencies.
   - **Brightness:** remove brightness gesture/slider (`PlayerControls`, `PlayerEnhancements`,
     `DeviceControls`, settings search entry) – has no effect on Quest.
   - **External players:** hide settings section (`ExternalPlayerPreferences`, `SettingsScreen`),
     hint (`ExternalPlayerHint`) and watch-screen hand-off (`WatchExternalPlayer`);
     always use the built-in player; don't register `ExternalPlaybackService`.
4. Meta Spatial SDK: passthrough, Mizuki UI as panel, lazy-follow player panel with subtitles.
