# Proguard rules for Anisuge KMP
# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /opt/android-sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.kts.

-keep class com.r3ap3redit.anisurgex.** { *; }
-keepclassmembers class com.r3ap3redit.anisurgex.** { *; }

-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.ViewModel { *; }

-keepattributes Signature,Annotation,InnerClasses,EnclosingMethod

# RxFFmpeg rules
-keep class io.microshow.rxffmpeg.** { *; }
-dontwarn io.microshow.rxffmpeg.**
-keepclasseswithmembernames class io.microshow.rxffmpeg.RxFFmpegInvoke {
    native <methods>;
}

# ── libmpv (dev.jdtech.mpv) — Android video playback ─────────────────────────
# The whole player runs on libmpv via JNI, and JNI crosses in BOTH directions:
#
#   Java → native : MPVLib.create/init/command/setPropertyString/... (native methods)
#   native → Java : libmpv resolves MPVLib by its literal name with
#                   FindClass("dev/jdtech/mpv/MPVLib") and invokes static callbacks
#                   (event / eventProperty overloads / logMessage) plus the
#                   EventObserver + LogObserver interfaces.
#
# Nothing in Kotlin calls those callbacks, so R8 treats them as unreachable and
# strips or renames them — and renaming the class breaks the FindClass lookup
# outright. Release builds then initialise mpv but never receive a single event,
# so playback silently never starts. It's silent rather than a crash because every
# MPVLib call in VideoPlayerSurface.kt is wrapped in runCatching {}.
#
# Debug builds are unaffected (isMinifyEnabled = false), which is the giveaway:
# if video plays via :composeApp:installPhoneDebug but not in release, this is why.
-keep class dev.jdtech.mpv.** { *; }
-keepclassmembers class dev.jdtech.mpv.** { *; }
-keepclasseswithmembernames class dev.jdtech.mpv.MPVLib {
    native <methods>;
}
-dontwarn dev.jdtech.mpv.**

# CloudStream library — keep all API classes for runtime plugin loading
-keep class com.lagradost.cloudstream3.** { *; }
-keep class com.lagradost.api.** { *; }
-dontwarn com.lagradost.cloudstream3.**
-dontwarn com.lagradost.api.**

# Rhino JavaScript engine
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
-keep class org.mozilla.javascript.engine.** { *; }
-dontwarn org.mozilla.javascript.engine.**
-dontwarn org.mozilla.javascript.optimizer.**
