# Room keep rules
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# kotlinx.serialization keep rules
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.aptledger.app.**$$serializer { *; }
-keepclassmembers class com.aptledger.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.aptledger.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
