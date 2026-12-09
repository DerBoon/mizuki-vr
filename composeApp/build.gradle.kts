import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.tasks.AbstractCopyTask
import org.gradle.api.tasks.bundling.Zip
import java.io.File
import java.util.Properties

abstract class BuildProcessServices {
    @get:javax.inject.Inject
    abstract val execOperations: org.gradle.process.ExecOperations
}
val buildProcesses = objects.newInstance<BuildProcessServices>().execOperations

val keystorePropertiesFile = rootProject.file("key.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

val localEnvFile = rootProject.file(".env.local")
val localEnvProperties = Properties()
if (localEnvFile.exists()) {
    localEnvProperties.load(localEnvFile.inputStream())
}

fun envOrProperty(name: String, defaultValue: String = ""): String {
    val gradleKey = name.lowercase().split('_').let { parts ->
        parts.first() + parts.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
    }
    // Blank values are treated as absent: CI passes -PsentryDsn="$SECRET", which is an
    // empty string when the secret is unset and would otherwise beat the hardcoded default.
    return listOfNotNull(
        project.findProperty(gradleKey)?.toString(),
        System.getenv(name),
        localEnvProperties.getProperty(name),
    ).firstOrNull { it.isNotBlank() } ?: defaultValue
}

val appVersionName = project.findProperty("appVersion")?.toString() ?: libs.versions.app.version.get()
val appBuildNum = project.findProperty("appBuildNumber")?.toString()?.toIntOrNull() ?: libs.versions.app.buildNumber.get().toInt()
val crashReporterUrl = envOrProperty("CRASH_REPORTER_URL")
val crashReporterAppName = envOrProperty("CRASH_REPORTER_APP_NAME", "Mizuki")
val crashReporterApiKey = envOrProperty("CRASH_REPORTER_API_KEY")
// Hardcoded default: the app is closed-source, so the DSN ships in the binary.
// Env/gradle property still overrides (e.g. to point a test build elsewhere).
val sentryDsn = envOrProperty("SENTRY_DSN",
    "https://abd71d64b2a3de3321937516053c37c4@o4512331115528192.ingest.us.sentry.io/4512526417920000")
val sentryEnvironment = envOrProperty("SENTRY_ENVIRONMENT", "production")
val discordClientId = envOrProperty("DISCORD_CLIENT_ID")
val discordLargeImageKey = envOrProperty("DISCORD_LARGE_IMAGE_KEY", "logo")
val discordSmallImageKey = envOrProperty("DISCORD_SMALL_IMAGE_KEY", "play")
val releaseStoreFile = keystoreProperties.getProperty("storeFile")?.takeIf { it.isNotBlank() }?.let { file(it) }
val hasReleaseSigningConfig = listOf("keyAlias", "keyPassword", "storePassword")
    .all { !keystoreProperties.getProperty(it).isNullOrBlank() } && releaseStoreFile?.exists() == true

// Sanitize version for installers (e.g., "0.9.9-20260316" -> "0.9.9")
val numericVersion = appVersionName.split("-")[0].split("+")[0]
// Ensure it has 3 parts for Windows (e.g., "0.9" -> "0.9.0")
val windowsVersion = numericVersion.split(".").let {
    when (it.size) {
        1 -> "${it[0]}.0.0"
        2 -> "${it[0]}.${it[1]}.0"
        3 -> "${it[0]}.${it[1]}.${it[2]}"
        else -> "${it[0]}.${it[1]}.${it[2]}" // Take first 3
    }
}
// Linux RPM version (no dashes, dots only)
val linuxVersion = appVersionName.replace("-", ".")

// macOS DMG version: jpackage requires MAJOR > 0, so remap 0.x.y → 1.x.y
val macosVersion = numericVersion.split(".").let {
    val major = it[0].toIntOrNull() ?: 0
    val adjustedMajor = if (major == 0) 1 else major
    when (it.size) {
        1 -> "$adjustedMajor.0.0"
        2 -> "$adjustedMajor.${it[1]}.0"
        3 -> "$adjustedMajor.${it[1]}.${it[2]}"
        else -> "$adjustedMajor.${it[1]}.${it[2]}"
    }
}

configurations.all {
    resolutionStrategy {
        force("com.squareup.okhttp3:okhttp:${libs.versions.okhttp.get()}")
        force("com.squareup.okhttp3:okhttp-sse:${libs.versions.okhttp.get()}")
        eachDependency {
            if (requested.group == "com.squareup.okhttp3" && requested.name.startsWith("okhttp")) {
                useVersion(libs.versions.okhttp.get())
                because("Align OkHttp artifacts to a single version")
            }
        }
    }
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kmpAppIconGenerator)
    alias(libs.plugins.buildConfig)
    alias(libs.plugins.googleServices)
}

kotlin {
    androidTarget()
    jvm("desktop")

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    // iOS targets are prepared but require commonMain JVM refactoring first.
    // See iosMain/ stubs and .github/workflows/build-release.yml for CI setup.
    // iosArm64()
    // iosSimulatorArm64()

    jvmToolchain(21)

    sourceSets {
        val desktopMain by getting

        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.icons)
            implementation(libs.compose.ui)
            implementation(libs.compose.resources)
            implementation(libs.compose.preview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.navigation.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            // Ktor HTTP client
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.client.websockets)
            // DataStore for session persistence
            implementation(libs.datastore.preferences.core)
            // Image loading
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            // Date/time
            implementation(libs.kotlinx.datetime)
            // Glassmorphism blur
            implementation(libs.haze)
            // FileKit (cross-platform native folder picker)
            implementation(libs.filekit.dialogs.compose)
            // Okio (path support for DataStore)
            implementation(libs.okio)
            // Lightweight HTML parsing (ASX pipelines / scrapers)
            implementation(libs.jsoup)
            // Sentry error reporting (crashes + in-app errors)
            implementation(libs.sentry.kmp)
            // NOTE: CloudStream/Aniyomi extension runtimes and their heavy transitive
            // deps (Rhino, Jackson, NewPipeExtractor, TMDB, cryptography, …) were removed
            // to cut desktop package size. Only Anisurge `.asx` packs remain.
        }

        androidMain.dependencies {
            implementation(libs.apng.core)
            implementation(libs.coil.gif)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.biometric)
            implementation(libs.androidx.lifecycle.process)
            implementation(libs.androidx.fragment)
            implementation(libs.backdrop)
            implementation(libs.kyant.shapes)
            implementation(libs.okhttp.core)
            implementation(libs.okhttp.sse)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.androidx.browser)
            // Native libmpv for Android (has ASS support via libass)
            implementation(libs.android.mpv)
            implementation("${libs.jna.get()}@aar")

            // MediaSession for earphone/headphone media button support
            implementation(libs.androidx.media3.session)
            implementation(libs.androidx.media3.exoplayer)
            implementation(libs.androidx.media3.exoplayer.hls)
            implementation(libs.androidx.media3.ui)
            implementation(libs.androidx.media3.transformer)
            implementation(libs.androidx.media3.muxer)
            implementation(libs.rxffmpeg)

            // Google Cast (Chromecast / Cast TVs) — stream URL casting, not iframe
            implementation(libs.play.services.cast.framework)
            implementation(libs.androidx.mediarouter)
            // MediaRouteChooserDialog extends AppCompatDialog
            implementation(libs.androidx.appcompat)

            // SAF Document access
            implementation(libs.androidx.documentfile)

            // QR generation and scanning for Android TV pairing
            implementation(libs.zxing.core)
            implementation(libs.zxing.android.embedded)
            // CloudStream AAR removed — ASX-only extensions.
        }

        desktopMain.dependencies {
            implementation(libs.apng.core)
            implementation(compose.desktop.currentOs)
            implementation(libs.compose.backhandler)
            implementation(libs.androidx.navigationevent)
            implementation(libs.kotlinx.coroutines.swing)
            // QR generation (2FA setup + pairing)
            implementation(libs.zxing.core)
            // JNA for getting AWT canvas WID for MPV playback
            implementation(libs.jna)

            // JNativeHook for cross-platform global media keys (earphone play/pause)
            implementation(libs.jnativehook)
            // D-Bus is Linux-only. The native transport requires libc which crashes on Windows.
            if (System.getProperty("os.name").lowercase().contains("linux")) {
                implementation(libs.dbus.java)
            } else {
                compileOnly(libs.dbus.java)
            }
            // JAVE: only ship FFmpeg native for the *target* OS (jave-all-deps pulls
            // win32+win64+linux*+osx ≈ 190MB into every package).
            implementation(libs.jave.core)
            val osName = System.getProperty("os.name").lowercase()
            val osArch = System.getProperty("os.arch").lowercase()
            val packagingWindows = gradle.startParameter.taskNames.any {
                it.contains("WindowsPortable", ignoreCase = true) ||
                    it.contains("packageMsi", ignoreCase = true) ||
                    it.contains("packageExe", ignoreCase = true)
            }
            when {
                packagingWindows || osName.contains("win") ->
                    implementation(libs.jave.windows)
                osName.contains("mac") || osName.contains("darwin") -> {
                    if (osArch.contains("aarch64") || osArch.contains("arm")) {
                        implementation(libs.jave.macos.arm64)
                    } else {
                        implementation(libs.jave.macos.x64)
                    }
                }
                else -> implementation(libs.jave.linux)
            }
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        val desktopTest by getting {
            dependencies {
                implementation("org.jetbrains.compose.ui:ui-test-junit4:${libs.versions.compose.plugin.get()}")
            }
        }
    }
}

afterEvaluate {
    // Meta Spatial SDK (quest flavor only): immersive passthrough scene + lazy-follow panel.
    listOf("questImplementation")
        .filter { configurations.findByName(it) != null }
        .forEach { configName ->
            listOf("meta-spatial-sdk", "meta-spatial-sdk-toolkit", "meta-spatial-sdk-vr").forEach { artifact ->
                dependencies.add(configName, "com.meta.spatial:$artifact:0.15.0")
            }
        }

    // Firebase Cloud Messaging (phone flavor only)
    val phoneConfigs = listOf(
        "phoneImplementation",
        "phoneDebugImplementation",
        "phoneReleaseImplementation"
    )
    phoneConfigs
        .filter { configurations.findByName(it) != null }
        .forEach { configName ->
            dependencies.add(configName, "com.google.firebase:firebase-messaging:24.1.0")
        }
}

buildConfig {
    packageName("com.r3ap3redit.anisurgex")
    buildConfigField("APP_VERSION", appVersionName)
    buildConfigField("APP_BUILD_NUMBER", appBuildNum)
    buildConfigField("CRASH_REPORTER_URL", crashReporterUrl)
    buildConfigField("CRASH_REPORTER_APP_NAME", crashReporterAppName)
    buildConfigField("CRASH_REPORTER_API_KEY", crashReporterApiKey)
    buildConfigField("DISCORD_CLIENT_ID", discordClientId)
    buildConfigField("DISCORD_LARGE_IMAGE_KEY", discordLargeImageKey)
    buildConfigField("DISCORD_SMALL_IMAGE_KEY", discordSmallImageKey)
    buildConfigField("SENTRY_DSN", sentryDsn)
    buildConfigField("SENTRY_ENVIRONMENT", sentryEnvironment)
    // Gates developer-only UI (e.g. the deliberate crash trigger) out of release builds.
    buildConfigField("IS_DEBUG_BUILD", (envOrProperty("ANISURGE_DEBUG_UI", "false")).toBoolean())
}

android {
    lint {
        lintConfig = file("lint.xml")
        abortOnError = true
        warningsAsErrors = true
        checkReleaseBuilds = true
    }
    namespace = "com.r3ap3redit.anisurgex"
    base.archivesName.set("mizuki")
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    // Configure JVM target for Android
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // Kotlin target options can also be here if using the newest KMP + AGP
    // but we'll stick to the androidTarget() registration above.

    defaultConfig {
        applicationId = "com.r3ap3redit.mizuki"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appBuildNum
        versionName = appVersionName
        manifestPlaceholders["appLabel"] = "Mizuki"
        manifestPlaceholders["forceTvUi"] = "false"
        manifestPlaceholders["questBuild"] = "false"
        manifestPlaceholders["activityOrientation"] = "unspecified"
    }

    flavorDimensions += "device"
    productFlavors {
        create("phone") {
            dimension = "device"
        }
        create("tv") {
            dimension = "device"
            applicationIdSuffix = ".tv"
            versionNameSuffix = "-tv"
            manifestPlaceholders["appLabel"] = "Mizuki TV"
            manifestPlaceholders["forceTvUi"] = "true"
            manifestPlaceholders["activityOrientation"] = "landscape"
            // Separate package id (.tv) — build with :composeApp:assembleTvRelease
            // for the slim TV app (default ABI = arm64 only, ~50MB).
        }
        create("quest") {
            dimension = "device"
            // Separate package id so it installs next to (not over) the regular app.
            applicationIdSuffix = ".quest"
            versionNameSuffix = "-quest"
            manifestPlaceholders["appLabel"] = "Mizuki VR"
            manifestPlaceholders["questBuild"] = "true"
            // Meta Spatial SDK targets Horizon OS (Android 14+).
            minSdk = 34
            // Build with :composeApp:assembleQuestDebug -Parm64Only=true (Quest 3 is arm64).
        }
    }

    sourceSets.getByName("phone").manifest.srcFile(
        "src/androidPhoneMain/AndroidManifest.xml"
    )
    sourceSets.getByName("quest").manifest.srcFile(
        "src/androidQuestMain/AndroidManifest.xml"
    )

    buildFeatures {
        compose = true
    }

    // ── APK size ──────────────────────────────────────────────────────────
    // Native player stack (libmpv + RxFFmpeg/ffmpeg) is ~38MB per ABI.
    //   arm64-only APK     ≈ 50–55MB   ← -Parm64Only=true (fast local/debug)
    //   "slim" universal   ≈ 100–110MB ← arm64 + armeabi-v7a (no x86)
    //   full universal     ≈ 180–200MB ← arm64 + v7a + x86_64 (3 copies of natives)
    // There is no free lunch: a true multi-arch APK must carry every .so set.
    // Prefer arm64 APKs for sideloading, or Play App Bundle (AAB) so Google serves one ABI per device.
    //
    // Default (release / CI / build.sh): arm64-v8a + armeabi-v7a + x86_64 split APKs + universal.
    //   -Parm64Only=true            → arm64-v8a only (~50MB, faster local builds)
    //   -PfullAbi=false             → skip v7a/x86_64 splits (pair with universalApk as needed)
    //   -PuniversalApk=false        → no universal APK (splits only when fullAbi)
    //   -PuniversalApk=true -PfullAbi=false → slim universal: arm64 + v7a only
    // Phone:  ./gradlew :composeApp:assemblePhoneRelease
    // TV:     ./gradlew :composeApp:assembleTvRelease
    splits {
        abi {
            isEnable = true
            reset()
            val arm64Only = project.findProperty("arm64Only")?.toString()?.toBoolean() == true
            // Default true so release builds ship all ABIs again (was gated behind flags).
            val fullAbi = !arm64Only &&
                project.findProperty("fullAbi")?.toString()?.toBoolean() != false
            val wantUniversal = !arm64Only &&
                project.findProperty("universalApk")?.toString()?.toBoolean() != false
            when {
                arm64Only -> include("arm64-v8a")
                // Fat universal (emulators + all phones) — large on purpose
                wantUniversal && fullAbi -> include("arm64-v8a", "armeabi-v7a", "x86_64")
                // Slim universal: real phones only (skip x86_64 emulator ABI)
                wantUniversal -> include("arm64-v8a", "armeabi-v7a")
                fullAbi -> include("arm64-v8a", "armeabi-v7a", "x86_64")
                else -> include("arm64-v8a")
            }
            isUniversalApk = wantUniversal
        }
    }

    packaging {
        jniLibs {
            // Compress .so inside the APK (smaller download; slight install cost).
            useLegacyPackaging = true
            // JNA / transitive AARs still ship dead ABIs — drop them from every APK.
            excludes += setOf(
                "**/mips/**",
                "**/mips64/**",
                "**/x86/**", // 32-bit Intel emulators only
            )
        }
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
            )
        }
    }

    signingConfigs {
        create("release") {
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
            storeFile = releaseStoreFile
            storePassword = keystoreProperties.getProperty("storePassword")
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            // Drop unused resources after R8 (needs minify).
            isShrinkResources = true
            signingConfig = if (hasReleaseSigningConfig) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    applicationVariants.all {
        outputs.all {
            val output = this as com.android.build.gradle.internal.api.ApkVariantOutputImpl
            output.outputFileName = output.outputFileName.replace("composeApp-", "mizuki-")
        }
    }
}

val androidPermissionNamespace = "http://schemas.android.com/apk/res/android"

tasks.register("checkAndroidForegroundServicePermissions") {
    group = "verification"
    description = "Verifies Android foreground service declarations have matching manifest permissions."

    val manifestFile = layout.projectDirectory.file("src/androidMain/AndroidManifest.xml")
    inputs.file(manifestFile)

    doLast {
        val manifest = manifestFile.asFile
        val document = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }.newDocumentBuilder().parse(manifest)

        val declaredPermissions = mutableSetOf<String>()
        val permissionNodes = document.getElementsByTagName("uses-permission")
        for (i in 0 until permissionNodes.length) {
            val node = permissionNodes.item(i) as org.w3c.dom.Element
            val name = node.getAttributeNS(androidPermissionNamespace, "name")
            if (name.isNotBlank()) declaredPermissions += name
        }

        val typePermissions = mapOf(
            "camera" to "android.permission.FOREGROUND_SERVICE_CAMERA",
            "connectedDevice" to "android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE",
            "dataSync" to "android.permission.FOREGROUND_SERVICE_DATA_SYNC",
            "health" to "android.permission.FOREGROUND_SERVICE_HEALTH",
            "location" to "android.permission.FOREGROUND_SERVICE_LOCATION",
            "mediaPlayback" to "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "mediaProjection" to "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION",
            "microphone" to "android.permission.FOREGROUND_SERVICE_MICROPHONE",
            "phoneCall" to "android.permission.FOREGROUND_SERVICE_PHONE_CALL",
            "remoteMessaging" to "android.permission.FOREGROUND_SERVICE_REMOTE_MESSAGING",
            "specialUse" to "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            "systemExempted" to "android.permission.FOREGROUND_SERVICE_SYSTEM_EXEMPTED",
        )

        val requiredPermissions = mutableSetOf<String>()
        val serviceNodes = document.getElementsByTagName("service")
        for (i in 0 until serviceNodes.length) {
            val service = serviceNodes.item(i) as org.w3c.dom.Element
            val typeValue = service.getAttributeNS(androidPermissionNamespace, "foregroundServiceType")
            if (typeValue.isBlank() || typeValue == "none") continue

            requiredPermissions += "android.permission.FOREGROUND_SERVICE"
            typeValue.split('|')
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "none" && it != "shortService" }
                .forEach { type ->
                    val permission = typePermissions[type]
                        ?: error("Unknown foregroundServiceType '$type' in ${manifest.relativeTo(projectDir)}. Update checkAndroidForegroundServicePermissions if this is a valid new Android type.")
                    requiredPermissions += permission
                }
        }

        val missingPermissions = requiredPermissions - declaredPermissions
        check(missingPermissions.isEmpty()) {
            "AndroidManifest.xml is missing foreground service permission(s): ${missingPermissions.sorted().joinToString(", ")}"
        }
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn("checkAndroidForegroundServicePermissions")
}

val googleServicesJsonCandidates = listOf(
    project.file("src/phone/debug/google-services.json"),
    project.file("src/debug/phone/google-services.json"),
    project.file("src/phone/google-services.json"),
    project.file("src/debug/google-services.json"),
    project.file("google-services.json")
)
val hasGoogleServicesJson = googleServicesJsonCandidates.any { candidate ->
    candidate.isFile && candidate.readText().contains("com.r3ap3redit.mizuki")
}

// TV flavor does not use Firebase notifications. Phone builds use Firebase only when
// a private google-services.json is available, so local/open-source builds still compile.
tasks.matching { it.name.endsWith("GoogleServices") }.configureEach {
    val isTvVariant = name.startsWith("processTv")
    // Quest: no Google Play Services / Firebase on Horizon OS, and the .quest package id
    // is not in google-services.json.
    val isQuestVariant = name.startsWith("processQuest")
    enabled = !isTvVariant && !isQuestVariant && hasGoogleServicesJson
}

compose {
    resources {
        packageOfResClass = "anisurge.composeapp.generated.resources"
    }
}

compose.desktop {
    application {
        mainClass = "com.r3ap3redit.anisurgex.MainKt"

        // Use Java 21 toolchain for running the application
        javaHome = javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(21))
        }.get().metadata.installationPath.asFile.absolutePath

        jvmArgs += listOf(
            "--add-opens=jdk.security.auth/com.sun.security.auth.module=ALL-UNNAMED",
            "--add-exports=jdk.security.auth/com.sun.security.auth.module=ALL-UNNAMED",
            "-Dfile.encoding=UTF-8",
            // HttpURLConnection otherwise silently drops Flix's required Origin header.
            "-Dsun.net.http.allowRestrictedHeaders=true",
            "-Xms128m",
            "-Xmx512m",
            "-XX:+UseG1GC",
            "-XX:G1ReservePercent=15",
            "-XX:+UseStringDeduplication",
        )

        nativeDistributions {
            // Compose registers AppImage when the `linux { }` DSL runs — even on macOS CI hosts.
            // Gate formats AND platform blocks by host OS (see compose-multiplatform #3814).
            val hostOs = System.getProperty("os.name").lowercase()
            val onMac = "mac" in hostOs || "darwin" in hostOs
            val onLinux = "linux" in hostOs
            val onWindows = "win" in hostOs

            when {
                onMac -> targetFormats(TargetFormat.Dmg)
                onLinux -> targetFormats(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.AppImage)
                onWindows -> targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            }

            packageName = "Mizuki"
            packageVersion = appVersionName
            description = "Mizuki — Multi-Platform Edition"
            copyright = "© 2026 Mizuki"
            vendor = "Mizuki"

            modules("jdk.security.auth", "jdk.crypto.ec", "java.desktop", "jdk.unsupported")

            // Official jpackage extra files — MSI/setup.exe/deb/rpm/AppImage all include these.
            // Populated by prepareWindowsAppResources / prepareLinuxAppResources before package.
            // Runtime path: System.getProperty("compose.application.resources.dir")
            // Layout: packaging/app-resources/{common,windows,linux}/ — do NOT put .gitkeep in
            // multiple platform dirs (Compose merges them and fails on duplicate .gitkeep).
            appResourcesRootDir.set(project.layout.projectDirectory.dir("packaging/app-resources"))

            if (onLinux) {
                linux {
                    iconFile.set(project.file("src/desktopMain/resources/logo.png"))
                    packageVersion = "${appVersionName.replace("-", ".")}.$appBuildNum"
                    shortcut = true
                    appCategory = "AudioVideo;Video;X-Entertainment;"
                    // Bundled libmpv under app-resources/linux/mpv (no dnf install required).
                }
            }

            if (onWindows) {
                windows {
                    iconFile.set(project.file("src/desktopMain/resources/logo.ico"))
                    packageVersion = windowsVersion
                    msiPackageVersion = windowsVersion
                    exePackageVersion = windowsVersion
                    // Per-user install avoids MSI 2318 ("file does not exist") when users lack admin rights.
                    perUserInstall = true
                    upgradeUuid = "d7e9b1a0-3f2d-4e9b-8a1c-5d6e7f8a9b0c"
                    shortcut = true
                    menu = true
                    menuGroup = "Mizuki"
                }
            }

            if (onMac) {
                macOS {
                    iconFile.set(project.file("src/desktopMain/resources/logo.icns"))
                    packageVersion = macosVersion
                    bundleID = "com.r3ap3redit.mizuki"
                }
            }
        }
    }
}

// Local ./gradlew run / runRelease: use bundled native/linux so playback works without
// `dnf install mpv-libs`. Release packages inject the same tree into lib/mpv/.
if ("linux" in System.getProperty("os.name").lowercase()) {
    val linuxMpvBundle = project.file("src/desktopMain/resources/native/linux")
    tasks.withType<JavaExec>().configureEach {
        if (name == "run" || name == "runRelease" || name == "runDistributable" || name == "runReleaseDistributable") {
            doFirst {
                if (linuxMpvBundle.isDirectory &&
                    (linuxMpvBundle.resolve("libmpv.so.2").exists() ||
                        linuxMpvBundle.listFiles()?.any { it.name.startsWith("libmpv.so") } == true)
                ) {
                    val existing = environment["LD_LIBRARY_PATH"]?.toString()
                        ?: System.getenv("LD_LIBRARY_PATH").orEmpty()
                    environment(
                        "LD_LIBRARY_PATH",
                        if (existing.isBlank()) linuxMpvBundle.absolutePath
                        else "${linuxMpvBundle.absolutePath}:$existing",
                    )
                    logger.lifecycle(
                        "[run] LD_LIBRARY_PATH includes bundled libmpv: ${linuxMpvBundle.absolutePath}",
                    )
                } else {
                    logger.warn(
                        "[run] no native/linux libmpv bundle — run scripts/bundle-linux-libmpv.sh " +
                            "or install mpv-libs for desktop playback",
                    )
                }
            }
        }
    }
}

tasks.register<Zip>("createPortableZip") {
    val osName = System.getProperty("os.name").lowercase()
    val osArch = System.getProperty("os.arch").lowercase()
    val platform = when {
        osName.contains("win") -> "windows"
        osName.contains("linux") -> "linux"
        osName.contains("mac") -> "macos"
        else -> "portable"
    }
    // Desktop ships native JVM + skiko for THIS arch (CI: win/linux x86_64, mac arm64+x64).
    val archLabel = when {
        osArch == "amd64" || osArch == "x86_64" -> "x86_64"
        osArch == "aarch64" || osArch == "arm64" -> "arm64"
        else -> osArch.replace(" ", "")
    }

    group = "compose desktop"
    description = "Creates a portable zip of the application"
    from("build/compose/binaries/main/app")
    archiveFileName.set("Mizuki-${appVersionName}.${appBuildNum}-${platform}-${archLabel}-portable.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    dependsOn("createDistributable")
    // Ensure this runs after other packaging tasks if they are in the graph to avoid implicit dependency warnings
    mustRunAfter(tasks.matching { it.name.startsWith("package") })
}

// ── Windows portable zip from any host (Fedora/Linux CI with Wine optional) ──
// jpackage packageExe only works on Windows. This task rebuilds a runnable
// Windows layout: Temurin JRE windows-x64 + skiko windows runtime + app jars
// + mpv-2.dll at the zip root. Output matches createPortableZip naming.
val skikoVersionForWindows = "0.9.37.4"
val windowsJreVersion = "21.0.11_10"
val windowsJreUrl =
    "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.11%2B10/OpenJDK21U-jre_x64_windows_hotspot_21.0.11_10.zip"
val skikoWindowsUrl =
    "https://repo1.maven.org/maven2/org/jetbrains/skiko/skiko-awt-runtime-windows-x64/$skikoVersionForWindows/skiko-awt-runtime-windows-x64-$skikoVersionForWindows.jar"

tasks.register("createWindowsPortableZip") {
    group = "compose desktop"
    description =
        "Cross-compile a Windows portable zip (JRE + skiko-windows + mpv-2.dll). Works on Linux/macOS hosts."

    dependsOn("createDistributable")

    val versionName = appVersionName
    val buildNum = appBuildNum
    val cacheDir = layout.buildDirectory.dir("windows-portable-cache")
    val stageDir = layout.buildDirectory.dir("compose/binaries/main/windows-portable/Mizuki")
    val distDir = layout.buildDirectory.dir("distributions")
    val zipName = "Mizuki-${versionName}.${buildNum}-windows-portable.zip"
    val mpvDll = project.file("src/desktopMain/resources/native/mpv-2.dll")
    val linuxAppJars = layout.buildDirectory.dir("compose/binaries/main/app/Mizuki/lib/app")

    inputs.dir(linuxAppJars)
    inputs.file(mpvDll).optional()
    outputs.file(distDir.map { it.file(zipName) })

    doLast {
        require(mpvDll.exists()) {
            "Missing $mpvDll — download libmpv Windows build (mpv-2.dll) into " +
                "composeApp/src/desktopMain/resources/native/ (see native/README.txt)"
        }

        val cache = cacheDir.get().asFile.also { it.mkdirs() }
        val jreZip = cache.resolve("OpenJDK21U-jre_x64_windows_hotspot_${windowsJreVersion}.zip")
        val skikoJar = cache.resolve("skiko-awt-runtime-windows-x64-$skikoVersionForWindows.jar")

        fun download(url: String, dest: File) {
            if (dest.exists() && dest.length() > 1_000_000L) {
                println("[createWindowsPortableZip] using cached ${dest.name}")
                return
            }
            println("[createWindowsPortableZip] downloading $url")
            dest.parentFile.mkdirs()
            ant.invokeMethod(
                "get",
                mapOf(
                    "src" to url,
                    "dest" to dest,
                    "skipexisting" to false,
                ),
            )
            require(dest.exists() && dest.length() > 0L) { "Download failed: $url → $dest" }
        }

        download(windowsJreUrl, jreZip)
        download(skikoWindowsUrl, skikoJar)

        val stage = stageDir.get().asFile
        delete(stage)
        stage.mkdirs()
        val appDir = stage.resolve("app").also { it.mkdirs() }
        val runtimeDir = stage.resolve("runtime")

        // Unpack Windows JRE (zip root is jdk-21.0.11+10-jre or similar).
        // Temurin ships read-only CDS archives (classes.jsa); wipe first so re-runs
        // do not hit "Permission denied" when Gradle copy tries to overwrite them.
        val jreUnpacked = cache.resolve("jre-unpacked")
        if (jreUnpacked.exists()) {
            jreUnpacked.walkBottomUp().forEach { f ->
                f.setWritable(true)
                f.delete()
            }
        }
        jreUnpacked.mkdirs()
        copy {
            from(zipTree(jreZip))
            into(jreUnpacked)
            // Ensure we can re-copy/delete on subsequent builds
            filePermissions { unix("0644") }
            dirPermissions { unix("0755") }
        }
        // Force user write on everything (CDS .jsa comes read-only from the zip)
        jreUnpacked.walkTopDown().forEach { it.setWritable(true) }

        val unpackedRoot = jreUnpacked.walkTopDown()
            .firstOrNull { it.isDirectory && it.resolve("bin/java.exe").exists() }
            ?: error("Could not find bin/java.exe inside Windows JRE zip")
        copy {
            from(unpackedRoot)
            into(runtimeDir)
            filePermissions { unix("0644") }
            dirPermissions { unix("0755") }
        }
        runtimeDir.walkTopDown().forEach { it.setWritable(true) }

        // App jars from current-OS createDistributable, swap Skiko native runtime
        val excludeName = listOf(
            "skiko-awt-runtime-linux",
            "skiko-awt-runtime-macos",
            "libskiko-linux",
            "libskiko-macos",
            "dbus-java-transport-native-unixsocket",
            "Mizuki.cfg", // rewritten below
        )
        copy {
            from(linuxAppJars) {
                exclude { el ->
                    val n = el.file.name
                    excludeName.any { n.contains(it) } ||
                        n.endsWith(".so") ||
                        n.endsWith(".dylib")
                }
            }
            into(appDir)
        }
        copy {
            from(skikoJar)
            into(appDir)
            rename { "skiko-awt-runtime-windows-x64-$skikoVersionForWindows.jar" }
        }
        // jpackage extracts native skiko next to jars and sets -Dskiko.library.path=$APPDIR.
        // Without the .dll (and icudtl.dat) on disk, Windows fails with:
        //   UnsatisfiedLinkError: Can't load library: ...\app\skiko-windows-x64.dll
        copy {
            from(zipTree(skikoJar)) {
                include("skiko-windows-x64.dll")
                include("skiko-windows-x64.dll.sha256")
                include("icudtl.dat")
            }
            into(appDir)
        }

        // Compose resources dir (logo etc.) — empty native/ is fine; DLL sits at zip root
        val resourcesDir = appDir.resolve("resources")
        resourcesDir.mkdirs()
        val logo = project.file("src/desktopMain/resources/logo.png")
        if (logo.exists()) {
            copy {
                from(logo)
                into(resourcesDir)
            }
        }
        // Single mpv-2.dll (+ small companions / ffmpeg) at zip root only — no 2× fat libmpv.
        val nativeDir = project.file("src/desktopMain/resources/native")
        val allNative = nativeDir.listFiles { f ->
            f.isFile && (f.name.endsWith(".dll", ignoreCase = true) || f.name.equals("ffmpeg.exe", ignoreCase = true))
        }?.toList().orEmpty()
        val player = allNative.firstOrNull { it.name.equals("mpv-2.dll", ignoreCase = true) }
            ?: allNative.firstOrNull { it.name.equals("libmpv-2.dll", ignoreCase = true) }
            ?: mpvDll
        val companions = allNative.filter { f ->
            val n = f.name.lowercase()
            n == "ffmpeg.exe" || (
                n.endsWith(".dll") &&
                    n !in setOf("mpv-2.dll", "libmpv-2.dll", "mpv.dll", "libmpv.dll") &&
                    f.length() < 40L * 1024 * 1024
                )
        }
        copy {
            from(player)
            into(stage)
            rename { "mpv-2.dll" }
        }
        if (companions.isNotEmpty()) {
            copy {
                from(companions)
                into(stage)
            }
        }

        // Native PE launcher (cross-built on Linux via zig). jpackage packageExe still
        // requires a Windows host for MSI/setup-style installers.
        val launcherSrc = project.file("native-windows/anisurgex_launcher.c")
        val launcherExe = project.file("native-windows/Mizuki.exe")
        val zigCandidates = listOf(
            layout.buildDirectory.get().asFile.resolve("windows-portable-cache/zig-linux-x86_64-0.14.0/zig"),
            File("/usr/bin/zig"),
            File(System.getProperty("user.home"), ".local/bin/zig"),
        )
        val zig = zigCandidates.firstOrNull { it.canExecute() }
        if (launcherSrc.exists() && zig != null) {
            println("[createWindowsPortableZip] building Mizuki.exe with ${zig.absolutePath}")
            buildProcesses.exec {
                commandLine(
                    zig.absolutePath, "cc",
                    "-target", "x86_64-windows-gnu",
                    "-O2", "-s",
                    launcherSrc.absolutePath,
                    "-o", launcherExe.absolutePath,
                    "-luser32", "-lshell32", "-lgdi32", "-lkernel32",
                )
            }
            // Zig often emits CONSOLE subsystem even with WinMain — force GUI (no cmd window).
            val pePatch = project.file("native-windows/pe_set_gui_subsystem.py")
            if (pePatch.exists() && launcherExe.exists()) {
                buildProcesses.exec {
                    commandLine("python3", pePatch.absolutePath, launcherExe.absolutePath)
                }
            }
        }
        if (launcherExe.exists()) {
            copy {
                from(launcherExe)
                into(stage)
            }
        } else {
            println("[createWindowsPortableZip] WARN: Mizuki.exe missing — only .bat launcher will ship")
        }

        // Fallback .bat — prefer javaw (no console); use start so the batch window can exit.
        val bat = stage.resolve("Mizuki.bat")
        bat.writeText(
            """
            @echo off
            setlocal
            set "DIR=%~dp0"
            set "JAVA=%DIR%runtime\bin\javaw.exe"
            if not exist "%JAVA%" set "JAVA=%DIR%runtime\bin\java.exe"
            set "APPDIR=%DIR%app"
            if not exist "%JAVA%" (
              echo Mizuki: bundled Java runtime not found.
              echo Expected: %DIR%runtime\bin\javaw.exe
              pause
              exit /b 1
            )
            rem Prefer bundled libmpv beside this launcher
            set "PATH=%DIR%;%PATH%"
            start "" "%JAVA%" ^
              -Dfile.encoding=UTF-8 ^
              -Dcompose.application.resources.dir="%APPDIR%\resources" ^
              -Dcompose.application.configure.swing.globals=true ^
              -Dskiko.library.path="%APPDIR%" ^
              -Djpackage.app-version=${versionName}.${buildNum} ^
              --add-opens=jdk.security.auth/com.sun.security.auth.module=ALL-UNNAMED ^
              --add-exports=jdk.security.auth/com.sun.security.auth.module=ALL-UNNAMED ^
              -cp "%APPDIR%\*" ^
              com.r3ap3redit.anisurgex.MainKt %*
            endlocal
            """.trimIndent() + "\n",
        )

        // README for end users
        stage.resolve("README-WINDOWS.txt").writeText(
            """
            Mizuki ${versionName}.${buildNum} — Windows portable

            1. Unzip this folder anywhere (keep the whole Mizuki/ directory).
            2. Double-click Mizuki.exe to launch (Mizuki.bat is a fallback).
            3. mpv-2.dll is included for desktop video playback (libmpv).

            First launch may take a few seconds while Skiko extracts native libs.
            SmartScreen may warn on unsigned builds — see signing/WINDOWS_SIGNING.md.

            Note: this is a portable PE launcher + bundled JRE, not a jpackage MSI.
            For a signed setup.exe/MSI, build on Windows:
              gradlew packageExe createPortableZip -PappVersion=$versionName -PappBuildNumber=$buildNum
            """.trimIndent() + "\n",
        )

        val dist = distDir.get().asFile.also { it.mkdirs() }
        // Convenience copy of the launcher next to the zip (not runnable alone)
        if (launcherExe.exists()) {
            copy {
                from(launcherExe)
                into(dist)
            }
        }
        val outZip = dist.resolve(zipName)
        if (outZip.exists()) outZip.delete()

        // Prefer system zip — Ant Zip chokes on large native jars / CDS archives
        val zipBin = listOf("/usr/bin/zip", "/bin/zip").firstOrNull { File(it).canExecute() }
        if (zipBin != null) {
            buildProcesses.exec {
                workingDir = stage.parentFile
                commandLine(zipBin, "-r", "-q", outZip.absolutePath, "Mizuki")
            }
        } else {
            // Fallback: Gradle Zip archive (slower, but no external tool)
            ant.withGroovyBuilder {
                "zip"("destfile" to outZip.absolutePath, "duplicate" to "preserve") {
                    "zipfileset"("dir" to stage.parentFile.absolutePath, "includes" to "Mizuki/**")
                }
            }
        }

        require(outZip.exists() && outZip.length() > 50_000_000L) {
            "Windows portable zip missing or too small: $outZip (${outZip.length()} bytes)"
        }
        println("[createWindowsPortableZip] wrote ${outZip.absolutePath} (${outZip.length() / 1024 / 1024} MB)")
    }
}

// Keep large mpv natives out of the desktop JAR — inject into the app image instead
// (Windows: mpv-2.dll tree; Linux: lib/mpv/*.so from scripts/bundle-linux-libmpv.sh).
tasks.matching { it.name == "desktopProcessResources" }.configureEach {
    (this as? org.gradle.language.jvm.tasks.ProcessResources)?.exclude(
        "native/**/*.dll",
        "native/**/*.so",
        "native/**/*.so.*",
        "native/**/*.dylib",
        "native/linux/**",
    )
}

/**
 * Copy a single libmpv (+ optional companion DLLs / ffmpeg.exe) into the Windows
 * jpackage app image next to Mizuki.exe.
 *
 * Rules:
 * - Ship **one** player DLL as `mpv-2.dll` (never both mpv-2.dll and libmpv-2.dll —
 *   that doubled portable zips to ~410MB with two ~112MB copies).
 * - Copy once to the app image root (where LibMpv probes first). Avoid triple-copy
 *   into app/ + resources/ which also bloats MSI/setup.
 */
fun Project.injectWindowsNativeLibs(appImageRoot: File) {
    if (!appImageRoot.isDirectory) return
    val nativeDir = file("src/desktopMain/resources/native")
    if (!nativeDir.isDirectory) {
        logger.warn("[injectWindowsNativeLibs] missing $nativeDir — Windows builds need mpv-2.dll (see native/README.txt)")
        return
    }

    val all = nativeDir.listFiles { f ->
        f.isFile && (f.name.endsWith(".dll", ignoreCase = true) || f.name.equals("ffmpeg.exe", ignoreCase = true))
    }.orEmpty().toList()

    val mpvSource = all.firstOrNull { it.name.equals("mpv-2.dll", ignoreCase = true) }
        ?: all.firstOrNull { it.name.equals("libmpv-2.dll", ignoreCase = true) }
        ?: all.firstOrNull { it.name.contains("mpv", ignoreCase = true) && it.name.endsWith(".dll", ignoreCase = true) }

    if (mpvSource == null) {
        logger.warn("[injectWindowsNativeLibs] no mpv-2.dll / libmpv-2.dll in $nativeDir — playback will fail")
        return
    }

    // Companion deps (small); exclude duplicate full libmpv under any name.
    val companions = all.filter { f ->
        val n = f.name.lowercase()
        when {
            n == "ffmpeg.exe" -> true
            !n.endsWith(".dll") -> false
            n == "mpv-2.dll" || n == "libmpv-2.dll" || n == "mpv.dll" || n == "libmpv.dll" -> false
            // Skip other multi‑MB accidental duplicates of the player
            f.length() > 40L * 1024 * 1024 && n.contains("mpv") -> false
            else -> true
        }
    }

    // One player DLL at the install root as mpv-2.dll
    val destMpv = appImageRoot.resolve("mpv-2.dll")
    mpvSource.copyTo(destMpv, overwrite = true)

    // Remove accidental duplicate fat libmpv next to the app if present from older packs
    listOf("libmpv-2.dll", "libmpv.dll", "mpv.dll").forEach { name ->
        val junk = appImageRoot.resolve(name)
        if (junk.isFile && junk.absolutePath != destMpv.absolutePath) {
            junk.delete()
        }
    }

    companions.forEach { src ->
        src.copyTo(appImageRoot.resolve(src.name), overwrite = true)
    }

    // One fat player DLL only (app image root). Do not also copy under app/resources —
    // that doubled portable zips and tripped CI ("2 mpv DLLs"). LibMpv probes the root first.
    val appDir = appImageRoot.resolve("app")
    if (appDir.isDirectory) {
        listOf("libmpv-2.dll", "libmpv.dll", "mpv.dll", "mpv-2.dll").forEach { name ->
            val underApp = appDir.resolve(name)
            if (underApp.isFile) underApp.delete()
            val underRes = appDir.resolve("resources").resolve(name)
            if (underRes.isFile) underRes.delete()
        }
    }

    val mb = destMpv.length() / (1024 * 1024)
    logger.lifecycle(
        "[injectWindowsNativeLibs] ${appImageRoot.name}: mpv-2.dll (${mb} MB) + ${companions.size} companion(s)",
    )
    require(destMpv.isFile && destMpv.length() > 1_000_000L) {
        "injectWindowsNativeLibs failed: mpv-2.dll missing or tiny at $destMpv"
    }
}

/** Allow local debug packages without libmpv: -PallowMissingLibmpv=true */
fun Project.allowMissingLibmpv(): Boolean =
    findProperty("allowMissingLibmpv")?.toString()?.equals("true", ignoreCase = true) == true

/**
 * Copy bundled Linux libmpv tree into `lib/mpv/` and ensure launchers export LD_LIBRARY_PATH.
 *
 * Source: `src/desktopMain/resources/native/linux/` produced by
 * `scripts/bundle-linux-libmpv.sh` (CI / local) before packaging.
 *
 * Fails the build when the bundle is missing (unless -PallowMissingLibmpv=true).
 * Silent skip previously shipped ~150MB packages with no player.
 */
fun Project.injectLinuxNativeLibs(appImageRoot: File) {
    if (!appImageRoot.isDirectory) return
    val candidates = listOf(
        file("packaging/app-resources/linux/mpv"),
        file("src/desktopMain/resources/native/linux"),
        file("src/desktopMain/resources/native"),
    )
    val libDir = candidates.firstOrNull { dir ->
        dir.isDirectory && dir.listFiles()?.any {
            it.isFile && (it.name == "libmpv.so.2" || it.name.startsWith("libmpv.so"))
        } == true
    }
    if (libDir == null) {
        val msg =
            "[injectLinuxNativeLibs] no bundled libmpv under native/linux or app-resources — " +
                "run scripts/bundle-linux-libmpv.sh (apt install libmpv2 / dnf install mpv-libs). " +
                "Override with -PallowMissingLibmpv=true only for debug builds."
        if (allowMissingLibmpv()) {
            logger.warn(msg)
            return
        }
        error(msg)
    }
    val files = libDir.walkTopDown().filter { f ->
        f.isFile && (
            f.name.endsWith(".so") ||
                f.name.contains(".so.") ||
                f.name == "libmpv.so" ||
                f.name == "BUNDLE.txt"
            )
    }.toList()
    if (files.none { it.name.startsWith("libmpv") }) {
        val msg = "[injectLinuxNativeLibs] $libDir has no libmpv.so*"
        if (allowMissingLibmpv()) {
            logger.warn(msg)
            return
        }
        error(msg)
    }
    // jpackage image: lib/mpv (launcher LD_LIBRARY_PATH + JNA absolute path)
    val dest = appImageRoot.resolve("lib/mpv")
    dest.mkdirs()
    copy {
        from(libDir) {
            exclude("README.txt")
        }
        into(dest)
        // Shared objects must be readable/executable for the dynamic linker
        filePermissions { unix("0755") }
    }
    dest.walkTopDown().filter { it.isFile }.forEach { f ->
        f.setReadable(true, false)
        f.setExecutable(true, false)
    }
    // Also under app/resources/mpv (compose.application.resources.dir layout)
    val appDir = appImageRoot.resolve("lib/app")
    if (appDir.isDirectory) {
        val res = appDir.resolve("resources/mpv")
        res.mkdirs()
        copy {
            from(libDir) {
                exclude("README.txt")
            }
            into(res)
            filePermissions { unix("0755") }
        }
        res.walkTopDown().filter { it.isFile }.forEach { f ->
            f.setReadable(true, false)
            f.setExecutable(true, false)
        }
    }
    patchLinuxLaunchersForMpv(appImageRoot, dest)
    val mb = files.sumOf { it.length() } / (1024 * 1024)
    logger.lifecycle(
        "[injectLinuxNativeLibs] copied ${files.size} libs → lib/mpv (${mb} MB) in ${appImageRoot.name}",
    )
    // Sanity: libmpv must exist after inject
    require(
        dest.resolve("libmpv.so.2").exists() ||
            dest.listFiles()?.any { it.name.startsWith("libmpv.so") } == true,
    ) {
        "[injectLinuxNativeLibs] lib/mpv missing libmpv after copy from $libDir"
    }
}

/**
 * Fix Linux launchers for bundled libmpv.
 *
 * Do **not** rename the jpackage ELF to `Mizuki.bin` and replace it with a shell script:
 * - A broken trimIndent left leading spaces before `#!/bin/sh`, so the wrapper never ran.
 * - jpackage resolves `lib/app/<exe-name>.cfg` from the real binary name → `Mizuki.bin.cfg` missing.
 * - File managers show `.bin` as the "app" icon and the script as a text file.
 *
 * Instead: restore any prior `.bin` split, leave the ELF as `bin/Mizuki`, and rely on
 * patchelf `$ORIGIN` + LibMpv absolute paths under `lib/mpv/`. AppRun still sets LD_LIBRARY_PATH
 * for AppImage. Shell launchers (if any) get a correct shebang-safe LD_LIBRARY_PATH inject.
 */
fun Project.patchLinuxLaunchersForMpv(appImageRoot: File, @Suppress("UNUSED_PARAMETER") mpvDir: File) {
    // Properly escaped for Gradle Kotlin (shell $ must not be eaten by string templates).
    // Every line starts at column 0 so shebang patches stay valid.
    val ldLibraryInject = buildString {
        appendLine("# Bundled libmpv (Mizuki) — set before exec")
        appendLine("""_ANI_ROOT="${'$'}(cd "${'$'}(dirname "${'$'}0")/.." && pwd)"""")
        appendLine("""for _mpv in "${'$'}_ANI_ROOT/lib/mpv" "${'$'}_ANI_ROOT/lib/app/resources/mpv" "${'$'}_ANI_ROOT/lib/app/resources"; do""")
        appendLine("""  if [ -d "${'$'}_mpv" ]; then""")
        appendLine("""    export LD_LIBRARY_PATH="${'$'}_mpv${'$'}{LD_LIBRARY_PATH:+:${'$'}LD_LIBRARY_PATH}"""")
        appendLine("  fi")
        appendLine("done")
        appendLine("unset _ANI_ROOT _mpv")
    }

    fun isElf(file: File): Boolean {
        if (!file.isFile || file.length() < 4L) return false
        return try {
            file.inputStream().use { ins ->
                val magic = ByteArray(4)
                ins.read(magic) == 4 &&
                    magic[0] == 0x7f.toByte() &&
                    magic[1] == 'E'.code.toByte() &&
                    magic[2] == 'L'.code.toByte() &&
                    magic[3] == 'F'.code.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun patchShellScript(script: File) {
        if (!script.isFile || !script.canRead()) return
        val text = try {
            script.readText()
        } catch (_: Exception) {
            return
        }
        // Must start with shebang at column 0
        if (!text.startsWith("#!")) return
        if ("_ANI_ROOT" in text || "lib/mpv" in text) return
        val nl = text.indexOf('\n')
        val patched = if (nl >= 0) {
            text.substring(0, nl + 1) + ldLibraryInject + "\n" + text.substring(nl + 1)
        } else {
            ldLibraryInject + "\n" + text
        }
        script.writeText(patched)
        script.setExecutable(true, false)
        logger.lifecycle("[injectLinuxNativeLibs] patched shell launcher ${script.name}")
    }

    val binDir = appImageRoot.resolve("bin")
    if (binDir.isDirectory) {
        // Undo previous broken Name + Name.bin split: restore ELF as the only launcher.
        binDir.listFiles()?.filter { it.isFile && it.name.endsWith(".bin") }?.forEach { binSide ->
            val mainName = binSide.name.removeSuffix(".bin")
            val main = File(binDir, mainName)
            if (isElf(binSide)) {
                binSide.copyTo(main, overwrite = true)
                main.setExecutable(true, false)
                binSide.delete()
                logger.lifecycle(
                    "[injectLinuxNativeLibs] restored jpackage ELF $mainName (removed broken .bin wrapper)",
                )
            }
        }
        binDir.listFiles()?.filter { it.isFile }?.forEach { f ->
            if (isElf(f)) {
                f.setExecutable(true, false)
            } else {
                patchShellScript(f)
            }
        }
    }

    // Always refresh AppRun with correct binary name + LD_LIBRARY_PATH (AppImage only).
    // Write with shebang at column 0 — never use trimIndent around #! with mixed inserts.
    val appRun = appImageRoot.resolve("AppRun")
    val appRunTemplate = project.file("linux-appimage/AppRun")
    if (appRunTemplate.isFile) {
        appRunTemplate.copyTo(appRun, overwrite = true)
        appRun.setExecutable(true, false)
        logger.lifecycle("[injectLinuxNativeLibs] wrote AppRun from linux-appimage/AppRun")
    } else {
        val body = buildString {
            appendLine("#!/bin/sh")
            appendLine("""SELF=${'$'}(dirname "${'$'}(readlink -f "${'$'}0")")""")
            appendLine("""for d in "${'$'}SELF/lib/mpv" "${'$'}SELF/lib/app/resources/mpv"; do""")
            appendLine("""  [ -d "${'$'}d" ] && export LD_LIBRARY_PATH="${'$'}d${'$'}{LD_LIBRARY_PATH:+:${'$'}LD_LIBRARY_PATH}"""")
            appendLine("done")
            appendLine("for bin in Mizuki Anisurge anisurgex; do")
            appendLine("""  [ -x "${'$'}SELF/bin/${'$'}bin" ] && exec "${'$'}SELF/bin/${'$'}bin" "${'$'}@"""")
            appendLine("done")
            appendLine("exit 1")
        }
        appRun.writeText(body)
        appRun.setExecutable(true, false)
    }
}

fun Project.desktopAppImageRoots(): List<File> = listOf(
    layout.buildDirectory.get().asFile.resolve("compose/binaries/main/app/Mizuki"),
    layout.buildDirectory.get().asFile.resolve("compose/binaries/main/app/Anisurge"),
    layout.buildDirectory.get().asFile.resolve("compose/binaries/main/appimage/Mizuki"),
)

/**
 * Stage Windows mpv-2.dll into packaging/app-resources/windows so jpackage MSI/EXE
 * always include it (compose.application.resources.dir).
 */
tasks.register("prepareWindowsAppResources") {
    group = "compose desktop"
    description = "Stage single mpv-2.dll into packaging/app-resources/windows for jpackage"
    val nativeDir = project.file("src/desktopMain/resources/native")
    val outDir = project.file("packaging/app-resources/windows")
    // Do NOT use inputs.dir() on a path that may be missing — Gradle 8 fails validation
    // even with optional() when the directory does not exist yet.
    inputs.files(
        provider {
            if (nativeDir.isDirectory) {
                project.fileTree(nativeDir) {
                    include("*.dll", "ffmpeg.exe")
                }
            } else {
                project.files()
            }
        },
    )
    outputs.dir(outDir)
    doLast {
        outDir.mkdirs()
        // Clear previous staged player DLLs
        outDir.listFiles()?.filter {
            it.name.endsWith(".dll", ignoreCase = true) || it.name.equals("ffmpeg.exe", ignoreCase = true)
        }?.forEach { it.delete() }

        if (!nativeDir.isDirectory) {
            logger.warn("[prepareWindowsAppResources] missing $nativeDir — MSI/setup will lack playback")
            return@doLast
        }
        val all = nativeDir.listFiles { f ->
            f.isFile && (f.name.endsWith(".dll", ignoreCase = true) || f.name.equals("ffmpeg.exe", ignoreCase = true))
        }.orEmpty().toList()
        val player = all.firstOrNull { it.name.equals("mpv-2.dll", ignoreCase = true) }
            ?: all.firstOrNull { it.name.equals("libmpv-2.dll", ignoreCase = true) }
        if (player == null) {
            logger.warn("[prepareWindowsAppResources] no mpv-2.dll in $nativeDir — MSI/setup will lack playback")
            return@doLast
        }
        player.copyTo(outDir.resolve("mpv-2.dll"), overwrite = true)
        all.filter { f ->
            val n = f.name.lowercase()
            n == "ffmpeg.exe" || (
                n.endsWith(".dll") &&
                    n !in setOf("mpv-2.dll", "libmpv-2.dll", "mpv.dll", "libmpv.dll") &&
                    f.length() < 40L * 1024 * 1024
                )
        }.forEach { it.copyTo(outDir.resolve(it.name), overwrite = true) }
        logger.lifecycle(
            "[prepareWindowsAppResources] staged mpv-2.dll " +
                "(${outDir.resolve("mpv-2.dll").length() / (1024 * 1024)} MB) → $outDir",
        )
    }
}

/**
 * True when [dir] contains a shippable libmpv soname (regular file or symlink).
 * Accepts libmpv.so / libmpv.so.2 / libmpv.so.2.* — not only startsWith + isFile
 * (broken isFile checks on some symlink edge cases left CI thinking the tree was empty).
 */
fun File.hasLinuxLibmpvBundle(): Boolean {
    if (!isDirectory) return false
    return listFiles()?.any { f ->
        if (f.isDirectory) return@any false
        val n = f.name
        n == "libmpv.so" || n == "libmpv.so.2" || n.startsWith("libmpv.so.")
    } == true
}

/**
 * Stage Linux libmpv tree into packaging/app-resources/linux/mpv for jpackage deb/rpm/AppImage.
 * Prefers CI output of scripts/bundle-linux-libmpv.sh (native/linux).
 *
 * CI must run the Bundle step (apt install libmpv2 + scripts/bundle-linux-libmpv.sh) before
 * packaging. This task will attempt a best-effort local bundle if the tree is missing, but
 * that only works when system libmpv is already installed on the agent.
 */
tasks.register("prepareLinuxAppResources") {
    group = "compose desktop"
    description = "Stage bundled libmpv into packaging/app-resources/linux/mpv for jpackage"
    val srcLinux = project.file("src/desktopMain/resources/native/linux")
    val outDir = project.file("packaging/app-resources/linux/mpv")
    // Soft input: empty when native/linux does not exist yet (created by bundle script / doLast).
    inputs.files(
        provider {
            if (srcLinux.isDirectory) {
                project.fileTree(srcLinux)
            } else {
                project.files()
            }
        },
    )
    outputs.dir(outDir)
    // Always re-stage when packaging — avoid stale empty outputs from a prior failed/partial run.
    outputs.upToDateWhen { false }
    doLast {
        // Wipe previous stage only (never wipe srcLinux here — that is the CI/local bundle source).
        if (outDir.exists()) {
            outDir.deleteRecursively()
        }
        outDir.mkdirs()
        srcLinux.mkdirs()

        var hasBundle = srcLinux.hasLinuxLibmpvBundle()
        if (!hasBundle) {
            // Best-effort: run bundle script if system libmpv is present (local / misconfigured CI).
            val script = rootProject.file("scripts/bundle-linux-libmpv.sh")
            if (script.isFile) {
                logger.lifecycle(
                    "[prepareLinuxAppResources] native/linux has no libmpv — " +
                        "running scripts/bundle-linux-libmpv.sh (requires system libmpv) …",
                )
                // Script may apt-get install libmpv2 via passwordless sudo on GHA when missing.
                val result = buildProcesses.exec {
                    commandLine("bash", script.absolutePath, srcLinux.absolutePath)
                    isIgnoreExitValue = true
                }
                hasBundle = srcLinux.hasLinuxLibmpvBundle()
                if (result.exitValue != 0 || !hasBundle) {
                    val listing = srcLinux.listFiles()?.map { it.name }?.take(20)?.joinToString()
                        ?: "(empty or unreadable)"
                    logger.error(
                        "[prepareLinuxAppResources] bundle-linux-libmpv.sh exit=${result.exitValue}; " +
                            "srcLinux=${srcLinux.absolutePath} listing=$listing",
                    )
                    if (!project.allowMissingLibmpv() && result.exitValue != 0) {
                        error(
                            "[prepareLinuxAppResources] bundle-linux-libmpv.sh failed (exit ${result.exitValue}). " +
                                "On CI the script auto-installs libmpv2 when sudo is available; " +
                                "check apt/network logs above. Manual: apt install libmpv2 && " +
                                "scripts/bundle-linux-libmpv.sh",
                        )
                    }
                }
            } else {
                logger.error("[prepareLinuxAppResources] missing ${script.absolutePath}")
            }
        } else {
            val mb = srcLinux.walkTopDown().filter { it.isFile }.sumOf { it.length() } / (1024 * 1024)
            logger.lifecycle(
                "[prepareLinuxAppResources] using existing native/linux bundle " +
                    "(${srcLinux.listFiles()?.size ?: 0} entries, ${mb} MB)",
            )
        }

        if (!srcLinux.hasLinuxLibmpvBundle()) {
            val msg =
                "[prepareLinuxAppResources] no native/linux libmpv bundle — " +
                    "run scripts/bundle-linux-libmpv.sh after installing libmpv " +
                    "(apt install libmpv2 / dnf install mpv-libs). " +
                    "CI must run the \"Bundle libmpv for Linux packages\" step before packaging " +
                    "(re-running an old workflow_dispatch keeps the old YAML without that step — " +
                    "start a new dispatch from App main). Override: -PallowMissingLibmpv=true"
            if (project.allowMissingLibmpv()) {
                logger.warn(msg)
                return@doLast
            }
            error(msg)
        }

        copy {
            from(srcLinux) {
                exclude("README.txt", "README.md", "**/.gitkeep")
            }
            into(outDir)
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        }
        val count = outDir.listFiles()?.size ?: 0
        val mb = outDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } / (1024 * 1024)
        logger.lifecycle("[prepareLinuxAppResources] staged $count files (${mb} MB) → $outDir")
        require(outDir.hasLinuxLibmpvBundle()) {
            "prepareLinuxAppResources: libmpv missing under $outDir after copy"
        }
        // Empty/tiny stage is always a packaging bug (full codec tree is tens of MB)
        if (mb < 5 && !project.allowMissingLibmpv()) {
            error(
                "prepareLinuxAppResources: staged only ${mb} MB under $outDir — " +
                    "expected full libmpv+deps bundle (usually 50–160 MB). Re-run bundle-linux-libmpv.sh",
            )
        }
    }
}

// Wire resource staging before every desktop package path
tasks.matching {
    it.name in setOf(
        "createDistributable",
        "packageMsi", "packageExe", "packageDeb", "packageRpm",
        "packageReleaseMsi", "packageReleaseExe", "packageReleaseDeb", "packageReleaseRpm",
        "prepareAppImageDir", "buildLinuxAppImage", "createPortableZip",
    )
}.configureEach {
    val osName = System.getProperty("os.name").lowercase()
    when {
        "win" in osName -> dependsOn("prepareWindowsAppResources")
        "linux" in osName -> dependsOn("prepareLinuxAppResources")
    }
}

// Compose merges common/ + linux|windows/ into one tree. Duplicate empty .gitkeep names
// fail the build (Gradle 8 Copy defaults). Prefer EXCLUDE for any leftover collisions.
// Also declare dependency on our staging tasks (Gradle 8 validation requires it).
tasks.configureEach {
    if (name != "prepareAppResources" && !name.contains("prepareAppResources", ignoreCase = true)) {
        return@configureEach
    }
    if (this is AbstractCopyTask) {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        exclude("**/.gitkeep")
        exclude("**/README.md")
    }
    val osName = System.getProperty("os.name").lowercase()
    when {
        "win" in osName -> dependsOn("prepareWindowsAppResources")
        "linux" in osName -> dependsOn("prepareLinuxAppResources")
    }
}

// Inject natives into the app image *before* jpackage packs MSI/EXE/deb (doFirst),
// and again after createDistributable (doLast). setup.exe / Linux deb were ~150MB without
// mpv because inject only ran after packaging had already frozen the payload — or
// inject silently no-op'd when the libmpv bundle was missing.
tasks.matching {
    it.name == "createDistributable" ||
        it.name == "packageMsi" ||
        it.name == "packageExe" ||
        it.name == "packageDeb" ||
        it.name == "packageRpm" ||
        it.name == "packageReleaseMsi" ||
        it.name == "packageReleaseExe" ||
        it.name == "packageReleaseDeb" ||
        it.name == "packageReleaseRpm"
}.configureEach {
    doFirst {
        val osName = System.getProperty("os.name").lowercase()
        val roots = project.desktopAppImageRoots().filter { it.isDirectory }
        when {
            "win" in osName -> roots.forEach { project.injectWindowsNativeLibs(it) }
            "linux" in osName -> roots.forEach { project.injectLinuxNativeLibs(it) }
        }
    }
    doLast {
        val osName = System.getProperty("os.name").lowercase()
        val roots = project.desktopAppImageRoots().filter { it.isDirectory }
        when {
            "win" in osName -> {
                if (roots.isEmpty()) {
                    logger.warn("[injectWindowsNativeLibs] no app image root after ${name}")
                }
                roots.forEach { project.injectWindowsNativeLibs(it) }
            }
            "linux" in osName -> {
                // createDistributable must leave a root; packaging without inject = no player
                if (roots.isEmpty() && name == "createDistributable" && !project.allowMissingLibmpv()) {
                    error(
                        "[injectLinuxNativeLibs] createDistributable produced no app image under " +
                            "compose/binaries/main/app — cannot inject libmpv",
                    )
                }
                roots.forEach { project.injectLinuxNativeLibs(it) }
                // Post-condition: at least one root has lib/mpv after inject
                if (!project.allowMissingLibmpv() && roots.isNotEmpty()) {
                    val ok = roots.any { r ->
                        val mpv = r.resolve("lib/mpv")
                        mpv.isDirectory && mpv.listFiles()?.any { it.name.startsWith("libmpv") } == true
                    }
                    if (!ok) {
                        error(
                            "[injectLinuxNativeLibs] after $name, no lib/mpv/libmpv.so* in app image. " +
                                "Run scripts/bundle-linux-libmpv.sh before packaging.",
                        )
                    }
                }
            }
        }
    }
}

// Portable zip + AppImage staging — inject before archive / appimagetool.
tasks.named("createPortableZip").configure {
    doFirst {
        val osName = System.getProperty("os.name").lowercase()
        val roots = project.desktopAppImageRoots().filter { it.isDirectory }
        when {
            "win" in osName -> roots.forEach { project.injectWindowsNativeLibs(it) }
            "linux" in osName -> roots.forEach { project.injectLinuxNativeLibs(it) }
        }
    }
}

// createWindowsPortableZip (cross-build): only one mpv-2.dll at zip root
tasks.named("createWindowsPortableZip").configure {
    doFirst {
        val nativeDir = project.file("src/desktopMain/resources/native")
        val lib = nativeDir.resolve("libmpv-2.dll")
        val mpv = nativeDir.resolve("mpv-2.dll")
        if (!mpv.exists() && lib.exists()) {
            lib.copyTo(mpv, overwrite = true)
        }
        // Drop the duplicate fat lib so the zip doesn't ship 2× ~112MB
        if (mpv.exists() && lib.exists() && mpv.absolutePath != lib.absolutePath) {
            lib.delete()
            logger.lifecycle("[createWindowsPortableZip] removed duplicate libmpv-2.dll (keeping mpv-2.dll only)")
        }
    }
}

val linux = System.getProperty("os.name").lowercase().let { "linux" in it }

if (linux) {
    tasks.register("prepareAppImageDir") {
        group = "compose desktop"
        description = "Copies AppRun, .desktop, and icon into the jpackage app-image directory for manual appimagetool conversion"

        dependsOn("createDistributable")

        doLast {
            val outputDir = layout.buildDirectory.dir("compose/binaries/main/app/Mizuki").get().asFile

            copy {
                from(projectDir.resolve("linux-appimage")) {
                    include("AppRun", "Anisurge.desktop")
                }
                from(project.file("src/desktopMain/resources/logo.png")) {
                    rename { "Mizuki.png" }
                }
                into(outputDir)
            }

            // Ensure AppRun is executable
            outputDir.resolve("AppRun").setExecutable(true, false)

            // Re-inject after AppRun copy (createDistributable may have run earlier)
            project.injectLinuxNativeLibs(outputDir)
        }
    }

    tasks.register("buildLinuxAppImage") {
        group = "compose desktop"
        description = "Builds an AppImage using appimagetool (requires appimagetool on PATH)"

        dependsOn("prepareAppImageDir")

        val appDir = layout.buildDirectory.dir("compose/binaries/main/app/Mizuki").get().asFile
        val outDir = layout.buildDirectory.dir("compose/binaries/main/appimage").get().asFile
        val versionName = appVersionName
        val buildNum = appBuildNum

        inputs.dir(appDir)

        val outputFile = outDir.resolve("Mizuki-${versionName}.${buildNum}-linux-x86_64.AppImage")

        outputs.file(outputFile)

        doFirst {
            outDir.mkdirs()
            copy {
                from(appDir)
                into(outDir.resolve("Mizuki"))
            }
        }

        doLast {
            buildProcesses.exec {
                workingDir = outDir.resolve("Mizuki")
                commandLine("appimagetool", ".", outputFile.absolutePath)
            }
            delete(outDir.resolve("Mizuki"))
        }
    }

    tasks.matching { it.name == "createPortableZip" }.configureEach {
        mustRunAfter("buildLinuxAppImage")
    }
}
