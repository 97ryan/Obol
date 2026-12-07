# Keep Kotlinx Serialization DTOs and Companion serializers intact under R8
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class app.obol.data.changelog.**$$serializer { *; }
-keepclassmembers class app.obol.data.changelog.** {
    *** Companion;
}
-keepclasseswithmembers class app.obol.data.changelog.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class app.obol.data.portability.**$$serializer { *; }
-keepclassmembers class app.obol.data.portability.** {
    *** Companion;
}
-keepclasseswithmembers class app.obol.data.portability.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities & database implementation
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
