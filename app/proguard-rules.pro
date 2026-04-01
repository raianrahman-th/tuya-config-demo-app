# Tuya SDK
-keep class com.thingclips.** { *; }
-keep class com.tencent.** { *; }
-keep class com.squareup.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class com.alibaba.fastjson.** { *; }
-dontwarn com.thingclips.**
-dontwarn com.squareup.**
-dontwarn okhttp3.**

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * implements androidx.room.DatabaseConfiguration { *; }
-keep @androidx.room.Entity class * { *; }

# Kotlin coroutines
-keepclassmembers class kotlinx.coroutines.** { *; }
