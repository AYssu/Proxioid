# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Compose
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Miuix UI
-keep class top.yukonga.miuix.** { *; }
-dontwarn top.yukonga.miuix.**

# Navigation
-keepnames class * extends android.os.Parcelable
-keep class androidx.navigation.** { *; }
-dontwarn androidx.navigation.**

# libxposed API 102
-dontwarn io.github.libxposed.annotation.**
-dontwarn io.github.libxposed.api.error.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}
