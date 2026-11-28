# app/proguard-rules.pro
# Keep Hilt generated classes
-keep class **_HiltModules { *; }
-keep class **_HiltComponents$* { *; }

# Keep Room generated classes
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep kotlinx.serialization & DTOs
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class asia.ownbangdream.yunoseek.data.remote.dto.** { *; }

# Keep WebView JS bridge (MathHeightBridge)
-keepclassmembers class asia.ownbangdream.yunoseek.ui.markdown.MathHeightBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

# Keep commonmark
-keep class org.commonmark.** { *; }

# Keep prism4j
-keep class io.noties.prism4j.** { *; }
