# ProGuard rules for HashtagSuggest App

# Keep model classes for serialization
-keep class com.hashtagsuggest.data.model.** { *; }
-keep class com.hashtagsuggest.domain.model.** { *; }

# Keep Moshi annotations
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# Moshi
-keep @com.squareup.moshi.JsonClass class *
-dontwarn com.squareup.moshi.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Retrofit
-keepattributes Signature
-keepattributes Exceptions
-dontwarn retrofit2.**

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Hilt
-keep class dagger.hilt.** { *; }
-dontwarn dagger.hilt.**

# EncryptedSharedPreferences
-keep class androidx.security.** { *; }
-dontwarn androidx.security.**

# General
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-keepattributes EnclosingMethod
