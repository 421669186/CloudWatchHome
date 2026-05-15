# CloudWatchHome ProGuard Rules

# Kotlin
-keep class kotlin.** { *; }
-keep class kotlinx.coroutines.** { *; }

# Hilt
-keep class dagger.** { *; }
-keep class javax.inject.** { *; }

# OkHttp
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# WebRTC
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

# TFLite
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# ZXing
-keep class com.google.zxing.** { *; }
-keep class com.journeyapps.barcodescanner.** { *; }

# Firebase
-keep class com.google.firebase.** { *; }

# JSON
-keep class org.json.** { *; }
