# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.vibecodingjapan.llrassistant.data.model.**$$serializer { *; }
-keepclassmembers class com.vibecodingjapan.llrassistant.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.vibecodingjapan.llrassistant.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
