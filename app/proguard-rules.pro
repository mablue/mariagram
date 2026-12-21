# Preserve readable crash stack traces in R8 mapping
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# BouncyCastle crypto provider & Nostr cryptography
-dontwarn org.bouncycastle.**
-keep class org.bouncycastle.jce.provider.** { *; }
-keep class com.example.nostr.** { *; }

# Room database & entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.**

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# Coroutines
-dontwarn kotlinx.coroutines.**

# WebRTC native JNI bindings (required for release audio/video calls)
-dontwarn org.webrtc.**
-keep class org.webrtc.** { *; }
-keep class io.getstream.webrtc.** { *; }
-keepattributes *Annotation*
-keepclassmembers class * {
    @org.webrtc.CalledByNative <methods>;
    @org.webrtc.CalledByNative <init>(...);
}

