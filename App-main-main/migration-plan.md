# Extension System Migration Plan: Bridge APK → Standalone Extensions

## Overview

Migrate from the single **AnymeX Runtime Bridge APK** (`anymex_runtime_host.apk`) model to **standalone Aniyomi-compatible extension APKs** (ReDantotsu/Dantotsu model). Keep the existing `batch_scrape` streaming as a **dual-mode option** — user chooses per-server.

---

## Architecture Before & After

```
BEFORE (current)
┌──────────────────────────────────────┐
│  Anisurge App (KMP Compose)          │
│  ┌────────────────────────────────┐  │
│  │  ExtensionRuntime (bridge APK) │  │
│  │  ┌──────────────────────────┐  │  │
│  │  │  ChildFirstClassLoader   │  │  │
│  │  │  ┌────────────────────┐  │  │  │
│  │  │  │  ALL extensions    │  │  │  │
│  │  │  │  (Aniyomi, Manga,  │  │  │  │
│  │  │  │   CloudStream,     │  │  │  │
│  │  │  │   Sora scripts)    │  │  │  │
│  │  │  └────────────────────┘  │  │  │
│  │  └──────────────────────────┘  │  │
│  └────────────────────────────────┘  │
│  One coroutines version for ALL      │
└──────────────────────────────────────┘

AFTER (target)
┌──────────────────────────────────────────────┐
│  Anisurge App (KMP Compose)                  │
│  ┌────────────────────────────────────────┐  │
│  │  NativeExtensionLoader                 │  │
│  │  ┌──────────┐ ┌──────────┐ ┌────────┐  │  │
│  │  │ AniPahe  │ │  Suzu    │ │ Gogo   │  │  │
│  │  │  APK     │ │  APK     │ │  APK   │  │  │
│  │  │ (own cls)│ │ (own cls)│ │(own cls)│  │  │
│  │  └──────────┘ └──────────┘ └────────┘  │  │
│  │  Each APK = own ClassLoader             │  │
│  │  Each APK = own coroutines version      │  │
│  └────────────────────────────────────────┘  │
│  + batch_scrape servers (existing, unchanged)│
└──────────────────────────────────────────────┘
```

---

## Phase 1: Add Standalone Extension Loader (New Files)

### 1.1 Native Extension Loader (Android)

**New file:** `composeApp/src/androidMain/kotlin/to/kuudere/anisuge/extensions/NativeExtensionLoader.kt`

This replaces the bridge APK approach. Loads extension APKs directly via `PathClassLoader` (like ReDantotsu).

**Reference:** `App/ref/ReDantotsu/app/src/main/java/eu/kanade/tachiyomi/extension/util/ExtensionLoader.kt`

Key methods to implement:
- `loadAnimeExtensions(context)`: Scan installed/packaged extension APKs → `PathClassLoader` → instantiate `AnimeSource` classes
- `loadMangaExtensions(context)`: Same for manga extensions
- `loadExtensionFromPath(path, isAnime)`: Load a single APK from private directory
- Metadata parsing: `tachiyomi.animeextension.class` / `tachiyomi.extension.class` from AndroidManifest

**Extension APK storage:** Keep current layout:
```
filesDir/
  exts/          ← anime extension APKs
  exts_manga/    ← manga extension APKs
  sora/          ← Sora scripts (unchanged)
```

**ClassLoader strategy:** Use plain `PathClassLoader` (parent-last for extension classes, parent-first for system/kotlin classes). Unlike current `ChildFirstClassLoader` that delegates to parent for non-AnymeX classes, the standalone model lets each extension APK be fully self-contained.

### 1.2 Common Expect/Actual Declaration

**Existing file (modify):** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/extensions/ExtensionRuntime.kt`

Add new expect declarations:
```kotlin
expect fun loadNativeAnimeExtensions(context: Any): List<NativeExtensionInfo>
expect fun loadNativeMangaExtensions(context: Any): List<NativeExtensionInfo>
```

### 1.3 Desktop Stub

**Existing file (modify):** `composeApp/src/desktopMain/kotlin/to/kuudere/anisuge/extensions/ExtensionRuntime.desktop.kt`

Add stub implementations that return empty lists (desktop already doesn't have extensions).

### 1.4 Extension Info Model

**Existing file (modify):** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/extensions/ExtensionSource.kt`

Add `ExtensionEngine.NATIVE_ANIYOMI` enum variant. Or reuse `ExtensionEngine.ANIYOMI` but mark sources loaded via native loader.

---

## Phase 2: Update ExtensionManager

### 2.1 Hybrid Source Loading

**Existing file:** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/extensions/ExtensionManager.kt`

Modify `loadInstalledSources()` to:
1. Load native extensions via `NativeExtensionLoader`
2. Convert `NativeExtensionInfo` → `ExtensionSource`
3. Merge with existing CloudStream + Sora sources
4. **Do NOT** call `runtime.loadInstalledSources()` anymore (that relied on the bridge APK)

### 2.2 Direct Streaming via Native Sources

**Existing file:** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/extensions/ExtensionManager.kt`

Modify `resolveStream()`:
- If source is native (Aniyomi extension APK):
  - Use `source.getEpisodeList(sAnime)` → map to episode list
  - Use `source.getVideoList(sEpisode)` → map to video URLs
  - Return `ExtensionStreamResult` with videos
- If source is batch_scrape server:
  - Keep existing flow (unchanged)

### 2.3 Search via Native Extensions

**Existing file:** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/extensions/ExtensionManager.kt`

Modify `ensureMapping()`:
- For native sources: call `source.getSearchAnime(page, query, filters)` instead of going through runtime bridge
- For Sora/CloudStream: keep existing flow

---

## Phase 3: Clean Up Bridge APK Code

### 3.1 Remove or Archive

**File:** `composeApp/src/androidMain/kotlin/to/kuudere/anisuge/extensions/ExtensionRuntime.android.kt`

- Remove: `loadRuntime()`, `install()` (runtime APK download), `remove()`
- Remove: `ChildFirstClassLoader` (inner class)
- Remove: `RUNTIME_URL` constant
- Remove: `bridge`/`bridgeClass`/`invoke()` (JNI-style method dispatch)
- Remove: `reloadBridgeForSource()`, `updateBridgeRegistry()`, `resolveBridgeSourceId()`
- Keep: `soraWebView` + Sora script infrastructure (integrated scripts still work)
- Keep: `CloudStreamPluginHost` loading
- Keep: `ExtensionPlatformFiles` (still needed for staging)
- Keep: `installExtension()` / `uninstallExtension()` — just update to not call bridge methods

**File:** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/extensions/ExtensionRuntime.kt`

- Remove expect declarations that were only for bridge APK
- Keep: `ExtensionSource`, `ExtensionEngine`, `ExtensionRuntimeState` models

**File:** `composeApp/src/desktopMain/kotlin/to/kuudere/anisuge/extensions/ExtensionRuntime.desktop.kt`

- Remove bridge-related actual declarations
- Keep stubs for native loading

### 3.2 Revert Coroutines

**File:** `App/gradle/libs.versions.toml`

Change `kotlinx-coroutines` from `1.9.0` back to `1.10.1`:
```toml
kotlinx-coroutines = "1.10.1"
```

No more compatibility issue — each extension APK ships its own coroutines.

---

## Phase 4: Server Registry — Add Native Extension Entries

### 4.1 Server Registration

**Existing file:** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/data/repository/ServerRepository.kt` (or wherever servers are managed)

When a native extension is installed, register it as a server entry with:
```kotlin
ServerInfo(
    id = "ext:${source.id}",
    name = source.name,
    apiSource = "native",        // triggers native extension flow
    playerType = PlayerType.EXOPLAYER,
    active = true,
)
```

### 4.2 WatchViewModel — Dual-Mode Dispatch

**Existing file:** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/screens/watch/WatchViewModel.kt`

In `switchServer()` / `loadVideoStream()`:
```kotlin
when (server.apiSource) {
    "native" -> loadExtensionStream(serverName, episodeNum, generation)
    else -> loadVideoStream(...)  // existing batch_scrape flow
}
```

The `loadExtensionStream()` method already exists and routes to `extensionManager.resolveStream()` — just needs to work with native sources.

---

## Phase 5: Extension APK Acquisition

### 5.1 Repository Integration

**Existing file:** `composeApp/src/commonMain/kotlin/to/kuudere/anisuge/extensions/ExtensionManager.kt`

The extension repository system already exists (`fetchedFromRepositories()`). Add a repo that serves Aniyomi-compatible extension APKs (e.g., from `https://aniyomi.org/extensions` or your own mirror).

### 5.2 Download & Install

**Existing file:** `composeApp/src/androidMain/kotlin/to/kuudere/anisuge/extensions/ExtensionRuntime.android.kt`

The `installExtension(path, isAnime)` method already copies APKs to `filesDir/exts/` or `filesDir/exts_manga/`. It just needs to:
1. Stop calling `invoke("getInstalledAnimeExtensions"...)`
2. Instead, trigger a refresh via `NativeExtensionLoader`

---

## Key Reference Files

### From ReDantotsu (`App/ref/ReDantotsu/`)

| File | What to copy/learn |
|---|---|
| `app/src/main/java/eu/kanade/tachiyomi/extension/util/ExtensionLoader.kt` | Extension APK loading via `PackageManager` + `PathClassLoader` + metadata parsing |
| `app/src/main/java/ani/dantotsu/parsers/AniyomiAdapter.kt` | How extensions are wrapped: `DynamicAnimeParser` → `AnimeHttpSource.getEpisodeList()` / `getVideoList()` / `getSearchAnime()` |
| `app/src/main/java/eu/kanade/tachiyomi/animesource/online/AnimeHttpSource.kt` | Base class for anime sources (the extension contract) |
| `app/src/main/java/eu/kanade/tachiyomi/animesource/model/Video.kt` | Video URL model (`videoUrl`, `headers`, `subtitleTracks`, `audioTracks`) |
| `app/src/main/java/eu/kanade/tachiyomi/animesource/model/SEpisode.kt` | Episode model (`url`, `name`, `episode_number`) |
| `app/src/main/java/eu/kanade/tachiyomi/animesource/model/SAnime.kt` | Anime search result model |
| `app/src/main/java/eu/kanade/tachiyomi/extension/anime/model/AnimeExtension.kt` | Extension metadata model (`Installed`, `sources`, `pkgName`, etc.) |
| `app/src/main/java/eu/kanade/tachiyomi/util/system/ChildFirstPathClassLoader.kt` | Parent-last `PathClassLoader` (optional — ReDantotsu's `ExtensionLoader` uses plain `PathClassLoader` directly) |

### From Your Existing App (`App/composeApp/src/`)

| File | What to modify |
|---|---|
| `commonMain/.../extensions/ExtensionRuntime.kt` | Remove bridge expect functions, add native loader expects |
| `commonMain/.../extensions/ExtensionManager.kt` | Hybrid loading: native + batch_scrape. Modify `ensureMapping()`, `resolveStream()` |
| `commonMain/.../extensions/ExtensionSource.kt` | Add native engine variant if needed |
| `commonMain/.../screens/watch/WatchViewModel.kt` | Dual dispatch: native vs batch_scrape servers |
| `androidMain/.../extensions/ExtensionRuntime.android.kt` | Replace bridge loading with NativeExtensionLoader. Keep Sora/CloudStream. |
| `desktopMain/.../extensions/ExtensionRuntime.desktop.kt` | Stub native methods |
| `commonMain/.../AppComponent.kt` | No changes needed (STREAMING_URL stays for batch_scrape) |
| `gradle/libs.versions.toml` | Revert `kotlinx-coroutines` to `1.10.1` |

---

## Flow Diagram

```
User opens anime info
       │
       ▼
Project-R API → anime details + episode metadata
       │
       ▼
User taps "Watch" → server selection dialog
       │
       ├─── batch_scrape server (Suzu, Anitaku, etc.)
       │         │
       │         ▼
       │    STREAMING_URL?action=batch_scrape → m3u8/stream URLs
       │         │
       │         ▼
       │    Player plays stream (existing flow, unchanged)
       │
       └─── native extension server (AniPahe, Gogo, etc.)
                 │
                 ▼
            NativeExtensionLoader → PathClassLoader loads extension APK
                 │
                 ▼
            source.searchAnime(query) → find matching anime
                 │
                 ▼
            source.getEpisodeList(sAnime) → episode URLs
                 │
                 ▼
            source.getVideoList(sEpisode) → video URLs + subtitles
                 │
                 ▼
            Player plays stream (same player, different source)
```

---

## Migration Order

1. **Phase 1**: Create `NativeExtensionLoader` (new file, no breaking changes)
2. **Phase 2**: Modify `ExtensionManager` to hybrid-load (backward compatible — keeps bridge APK fallback)
3. **Phase 3**: Test native loading works end-to-end for one extension
4. **Phase 4**: Wire server registry + WatchViewModel dual-mode
5. **Phase 5**: Clean up bridge APK code + revert coroutines
6. **Phase 6**: Add extension repository URLs + download UX