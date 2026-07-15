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
