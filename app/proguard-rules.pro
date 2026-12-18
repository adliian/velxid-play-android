-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class id.web.velxid.play.data.**$$serializer { *; }
-keepclassmembers class id.web.velxid.play.data.** {
    *** Companion;
}
-keepclasseswithmembers class id.web.velxid.play.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
