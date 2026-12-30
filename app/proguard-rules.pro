# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class com.eva.inc.pandora.unofficial.** {
    *** Companion;
}
-keepclasseswithmembers class com.eva.inc.pandora.unofficial.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.eva.inc.pandora.unofficial.**$$serializer { *; }
-keepclassmembers class com.eva.inc.pandora.unofficial.** {
    *** write$Self$*;
}
