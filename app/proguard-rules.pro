# app/proguard-rules.pro
# Keep Hilt generated classes
-keep class **_HiltModules { *; }
-keep class **_HiltComponents$* { *; }

# Keep Room generated classes
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep commonmark
-keep class org.commonmark.** { *; }

# Keep prism4j
-keep class com.squareup.prism4j.** { *; }
