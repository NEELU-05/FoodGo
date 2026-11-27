# Keep Room entities & kotlinx.serialization models if R8 is enabled
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
