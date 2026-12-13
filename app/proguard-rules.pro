# Jetpack Compose runtime/compiler-generated classes and metadata.
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod
-keep class androidx.compose.** { *; }
-keep class androidx.lifecycle.viewmodel.compose.** { *; }
-dontwarn androidx.compose.**

# Kotlin metadata and kotlinx.serialization generated serializers (when present).
-keepattributes *Annotation*,InnerClasses,EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class **$$serializer { *; }
-keepclassmembers class **$Companion { kotlinx.serialization.KSerializer serializer(...); }
-dontwarn kotlinx.serialization.**

# usb-serial-for-android discovers driver implementations and USB interfaces reflectively.
-keep class com.hoho.android.usbserial.** { *; }
-dontwarn com.hoho.android.usbserial.**


# Kotlin Coroutines: preserve coroutine debug metadata and reflective runtime helpers.
-keepattributes SourceFile,LineNumberTable,RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Kotlin serialization generated serializers (kept for optional protocol/catalog payloads).
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class **$$serializer { *; }

# Room rules are intentionally defensive: Room is not currently a direct app dependency.
# If Room is introduced, generated database/DAO implementations must remain discoverable.
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Keep diagnostic parsers and protocol model metadata stable under R8.
-keepclassmembers class com.example.elmdiag.domain.** {
    *** Companion;
}
