# kotlinx.serialization (dari panduan resmi library)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class id.tenggat.app.**$$serializer { *; }
-keepclassmembers class id.tenggat.app.** { *** Companion; }
-keepclasseswithmembers class id.tenggat.app.** { kotlinx.serialization.KSerializer serializer(...); }
