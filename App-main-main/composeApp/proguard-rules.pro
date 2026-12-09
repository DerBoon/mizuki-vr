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
