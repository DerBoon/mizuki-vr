# Anisuge — Changes from 0.16.8 → 0.17.0

**Range:** `0.16.8` (build 134) → `0.17.0` (build 139)  
**Platforms:** Android, Desktop (and shared KMP), Android TV

---

## Version map

| Version | Build | Highlights |
|--------|------:|------------|
| **0.16.8** | 134 | Compose crash fix (SurfaceView removal) |
| **0.16.9** | 135 | Build bump |
| **0.16.10** | 136 | Compose crash fix (AndroidView removal) |
| **0.16.15** | 137 | D-pad focus on bottom nav |
| **0.16.30** | 138 | Crash hardening, OP ranks, chat images @ L10 |
| **0.16.31** | 138 | Chat member sheet tweaks |
| **0.17.0** | 139 | Security, sessions, chat depth, Cast, streaming fixes, XP 75 |

---

## Highlights (what’s new for users)

### Security & account
- **App lock** with optional **biometrics** (fingerprint / face)
- **TOTP 2FA** setup (Google Authenticator–style): QR code + manual key
- **Security** settings tab polished (layout, hierarchy, single-line actions)
- **Sessions** page: list logged-in devices and **revoke** them
- Safer biometrics on Android without requiring an AppCompat theme (`FragmentActivity`)

### Community chat
- **Reply** UI, quote jump, and open chat from **reply/mention** push notifications
- **Emoji reactions** on messages
- Deep links: **scroll + flash** the highlighted message
- **Chat images** unlock at **level 10+** (not staff-only); large images compressed to **WebP** before upload
- **Live looping video PFPs** in chat (premium video avatars)
- Premium video avatar encode: **6s WebM** with **MP4** fallback
- Newly equipped **avatar frames** show correctly for other users
- Smoother chat scroll/list behavior and lock UX when opening chat

### Notifications
- Check BFF FCM status and **register on app open**
- Re-register FCM when opening community chat (more reliable push)

### Streaming & player
- **Google Cast** (Chromecast / Cast TVs) on Android with **softsubs** (ASS/SRT → WebVTT, HLS subtitles)
- Cast uses LAN stream proxy (headers, PNG-TS strip, offline files); local mpv pauses while casting
- **Default Sub/Dub** preference honored when a stream starts
- **Anikoto-M3 / Aniko** proxy + softsub download improvements (full segment fetch for range-hostile CDNs / disguised PNG+TS)
- **Flix-IF** berry rewards fix (embed/iframe path)
- Android TV: lean player chrome, auto server failover, better D-pad rail/exit dialog

### Levels, XP & cosmetics
- Watch episode XP shown as **+75** (was +30 in UI; once per episode, no daily cap)
- XP fields use **Long (64-bit)** so levels can go past the old Int32 / ~L91 cap
- **One Piece–style level ranks** in Settings and community chat
- Chat Images perk text/UI aligned to **level 10**

### Games & deep links
- **Mines**: profit UI + flash feedback
- Anime **share** and **anisurgex://** deep links open the correct screen
- Chat XP layout polish on watch screen

### Stability
- Multiple **“pending composition”** crash fixes (SurfaceView / AndroidView / focus teardown)
- Crash reporter: write full payload to disk so stacks survive Intent/Binder loss
- DataStore / FGS timeout / crash-handoff hardening
- Clear focus before screen teardown (auth, watch, dialogs)

---

## Detailed changes by area

### Stability & crashes
- Fix pending composition crash on **SurfaceView** removal (`0.16.8`)
- Fix pending composition crash on **AndroidView** removal (`0.16.10`)
- Clear focus before teardown to avoid pending composition crash
- Harden crash reporting (disk fallback for stack traces)
- Harden DataStore, foreground service timeouts, and crash handoff

### Android TV & navigation
- D-pad focus on bottom nav (`0.16.15`)
- TV exit dialog focusable; rail → content focus; smaller home scale
- Lean TV player chrome (hide clutter: cast, lock, comments, etc. as appropriate)
- Auto server failover when a stream fails on TV

### Casting (Android)
- Chromecast / Cast via default media receiver
- Softsubs: convert ASS/SRT → WebVTT; inject HLS `SUBTITLES` into master playlist
- Stream + subtitles through local LAN proxy (referers, PNG-TS strip, offline)

### Streaming / downloads
- Anikoto / Aniko: full segment fetch when CDN ignores Range or serves disguised PNG+TS
- Softsub path improvements for live + download flows
- Honor default language (Sub/Dub) at stream start from home, continue, info, TV shell, watch

### Community chat
- Reply + quote jump; notification deep link → message flash/scroll
- Emoji reactions
- Image attach for L10+; WebP conversion for large uploads
- Video PFPs: encode (6s WebM + MP4 fallback), poster, loop playback in chat
- Avatar frames: prefetch + show newly equipped frames for peers
- Smoother chat + app-lock interaction when entering chat

### Settings & security
- New **Security** tab: app lock, biometrics, TOTP 2FA (QR + key)
- New **Sessions** tab: devices list + revoke
- Layout polish (no nested scroll issues; action buttons stay single-line)

### Notifications
- FCM register on app open + BFF status check
- Re-register when opening community chat
- Reply/mention push opens chat at the right message

### Levels / economy / games
- Watch XP **75** in level UI
- XP types → Long for high levels
- One Piece ranks (settings + chat)
- Flix-IF berry rewards; Mines profit UI + flash

### Deep links & share
- Anime share and `anisurgex` deep links route to the intended screen

---

## Known version bumps (build numbers)

| Version | Build |
|---------|------:|
| 0.16.8 | 134 |
| 0.16.9 | 135 |
| 0.16.10 | 136 |
| 0.16.15 | 137 |
| 0.16.30–0.16.31 | 138 |
| **0.17.0** | **139** |

---

## Notes for release / ops

- **BFF** must match for 2FA, sessions, FCM status, chat reactions/replies, video PFP upload, and watch XP **75** (redeploy if not already live).
- **Admin releases** (anisurge.lol): bump the single stable row per platform for `0.17.0` / build `139` when shipping public builds.
- Cast requires Android + same-LAN proxy; softsubs depend on successful WebVTT conversion for the active track.

---

## Commit range (app repo)

```
920983bf  0.16.8 (134): fix 'pending composition' crash on SurfaceView removal
… (intermediate 0.16.x work)
6bab526c  chore: bump app version to 0.17.0 (build 139)
```

Primary feature commits near the top of the range include Cast, security/2FA, sessions, chat replies/reactions, video PFPs, Anikoto proxy/subs, and watch XP 75.
