# Keep Kotlin Serialization models & serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.data.model.**$$serializer { *; }
-keep,includedescriptorclasses class com.example.data.repository.**$$serializer { *; }
-keepclassmembers class com.example.data.model.** {
    *** Companion;
}
-keepclassmembers class com.example.data.repository.** {
    *** Companion;
}

# Keep Room entities & generated database classes
-keep class com.example.data.local.** { *; }
-keep class com.example.data.model.TrackEntity { *; }

# Keep Service and AppWidgetProvider entry points referenced in AndroidManifest.xml
-keep class com.example.audio.PlaybackService { *; }
-keep class com.example.widget.ToMusicWidgetProvider { *; }
-keep class com.example.ToMusicApplication { *; }
-keep class com.example.MainActivity { *; }

# Keep Media3 reflection/session hooks
-keepclassmembers class androidx.media3.** { *; }
-dontwarn androidx.media3.**
