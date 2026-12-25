# Keep Media3 / ExoPlayer classes intact for reflection
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature
-keepattributes *Annotation*

# Keep app data models
-keep class com.febri.tv.data.model.** { *; }
