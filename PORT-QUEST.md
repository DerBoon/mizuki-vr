# Mizuki VR (Meta Quest 3 port)

Private experimental port of Mizuki for Meta Quest 3.

- Source imported from `DerBoon/App-main`, branch `pr/cast-and-external-player`, commit `e78c36e`.
- Goal: Mizuki as an immersive passthrough app – browse UI as a panel, video + subtitles
  in a smaller panel that lazily follows the head (no hard head-lock).
- CI: `.github/workflows/quest-apk.yml` builds an arm64 debug APK on every push to `main`
  and publishes it as the rolling release `quest-latest`.

## Status

1. Import + CI build of the unchanged phone app (test on Quest as a 2D window).
2. Next: `quest` product flavor with Meta Spatial SDK, passthrough, lazy-follow player panel.
