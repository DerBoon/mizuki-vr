# Build and lint compatibility

The root app uses Gradle 8.14.7, Kotlin 2.4.21, Compose 1.11.1, AGP 8.13.2,
and a JDK 21 toolchain. The complete wrapper and distribution are pinned to
Gradle's published checksums. Android min/target/compile SDKs remain 26/35/36.
Package IDs, signing, app version/build, and release artifact names are unchanged.
Builds default to a 4 GiB heap, one worker, and in-process Kotlin compilation.
Persistent Gradle daemons are disabled to release Java memory when a build finishes.

Lint 9.5.1 is selected independently of AGP to understand Kotlin 2.4 metadata.
R8 9.1.57 is pinned through pluginManagement.buildscript, following R8's official
override mechanism and Android's Kotlin compatibility table. AGP 8.13.2's embedded
shrinker otherwise emits Kotlin metadata parsing warnings during release builds.
AGP reports that this override is experimental; that build-tool notice is expected.
The previous analyzer produced incorrect Compose return-type findings.
`kotlinx-datetime` is explicitly aligned to `0.8.0-0.6.x-compat`, which Android
already resolved transitively, so desktop also supports `kotlin.time` without
removing compatibility for dependencies using the old date/time types.
Compose dependency catalog entries retain the exact coordinates previously
provided by the Compose plugin, including Material3 1.9.0 and icons 1.7.3.

## Checks

Run with JDK 21:

```sh
./gradlew :composeApp:lintPhoneDebug :composeApp:lintTvDebug \
  :composeApp:testPhoneDebugUnitTest :composeApp:testTvDebugUnitTest \
  :composeApp:desktopTest --no-parallel --max-workers=1
./gradlew :composeApp:assemblePhoneDebug :composeApp:assembleTvDebug \
  :composeApp:assemblePhoneRelease :composeApp:assembleTvRelease
```

On the matching desktop host, run the existing release packaging tasks, then:

```sh
python3 scripts/verify-desktop-artifacts.py --platform linux --arch x86_64
# Windows: --platform windows --arch x86_64
# macOS: --platform macos --arch arm64 (or x86_64)
```

The verifier requires every package format, checks ZIP CRCs, reads the bundled
JVM's actual ELF/PE/Mach-O architecture, checks the Skiko runtime, and verifies
bundled Linux/Windows mpv files. Linux builds DEB/RPM/AppImage/ZIP; Windows builds
MSI/EXE/ZIP; macOS builds DMG/ZIP separately for arm64 and x64. Existing macOS
playback relies on Homebrew libmpv; package checks do not establish that macOS
media libraries are bundled. Intel builds under Rosetta do not establish physical
Intel hardware coverage.

The release workflow also runs on relevant pull requests and includes Android
lint/unit checks and desktop tests before packaging. Pull requests cannot invoke
its release-publishing job. Manual verification uses `create_release=false`.
Release lint bypasses have been removed. Linux UI tests use Xvfb on CI.

## Deliberate lint exceptions

`composeApp/lint.xml` lists narrowly matched exceptions. There is no lint baseline,
global warning suppression, or disabled error checking; remaining warnings fail CI.

- Dependency and SDK upgrade suggestions apply only to build/catalog configuration
  files. Keeping the existing runtime stack and Android target is intentional.
- JNA 5.14.0 and RxFFmpeg 4.9.0 contain existing x86_64 binaries without 16 KB page
  alignment. Matching vendor findings are excluded; this does **not** make those
  binaries compatible with 16 KB page-size devices. Replacing/rebuilding them is
  a separate native-library migration. Other alignment findings remain enabled.
- The vendor `androidx.lifecycle.lint.LifecycleRuntimeIssueRegistry` references an
  unavailable Kotlin UAST method. Lint skips its `UnsafeLifecycleWhenUsage` and
  `RepeatOnLifecycleWrongUsage` checks. Its diagnostic is documented and matched
  specifically; Android, Compose, and other lifecycle checks remain enabled.
- Existing generated launcher shapes/duplicate artwork and the densityless TV
  banner retain their branding. The unused Android app_logo drawable was removed.
- TV intentionally requests landscape; the phone flavor retains unspecified
  orientation. Only that fixed-orientation advisory is excluded.

Local annotations document legacy serialized extension IDs, old Android memory
callbacks/bar coloring, plugin resource loading, heterogeneous notification extras,
JNA's concrete Structure-array cast, raw native video pointer forwarding with
Compose accessibility controls, permission-name constants in the SDK-tested
permission policy, and a URL fallback for non-URI-compliant legacy scraper paths.
These annotations retain compatibility behavior rather than suppressing all
warnings in a source set.

## Regression coverage

New tests cover separate image/video grants, Android 14 selected-media access,
legacy Android storage grants, signed URL escaping, and legacy URL tolerance.
Existing stale expectations are updated for committed Home2-first priority and
visible extension settings. HLS quality selection now validates its fragment and
retains both separate audio declarations. Desktop UI tests use the current
Compose test-rule factory.

Runtime verification requires actual devices/emulators and matching OS runners.
Build success alone is not evidence of successful authentication, streaming,
background downloads, or native playback on every supported device.
