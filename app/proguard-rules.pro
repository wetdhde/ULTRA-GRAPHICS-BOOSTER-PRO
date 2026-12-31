# Preserve kotlinx.serialization metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ultragraphics.boosterpro.data.model.**$$serializer { *; }
-keepclassmembers class com.ultragraphics.boosterpro.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.ultragraphics.boosterpro.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve Room generated implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
