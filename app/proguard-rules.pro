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

# JSON-backed diagnostic models and offline asset catalog records.
-keep class com.example.elmdiag.domain.PidDefinition { *; }
-keep class com.example.elmdiag.domain.CustomPidDefinition { *; }
-keep class com.example.elmdiag.domain.ProtocolPidDefinition { *; }
-keep class com.example.elmdiag.domain.ObdReading { *; }
-keep class com.example.elmdiag.domain.TroubleCode { *; }
-keep class com.example.elmdiag.data.CarCatalogModel { *; }
-keep class com.example.elmdiag.data.CarCatalogMake { *; }
-keep class com.example.elmdiag.data.ModuleRoleHint { *; }
-keep class com.example.elmdiag.data.ModuleMakePriority { *; }
-keep class com.example.elmdiag.data.ObdLocationEntry { *; }
-keep class com.example.elmdiag.data.BrandDtcEntry { *; }
-keep class com.example.elmdiag.data.SessionMetric { *; }
-keep class com.example.elmdiag.data.SessionDiagnosticSnapshot { *; }
-keep class com.example.elmdiag.data.SessionReport { *; }

# Room is optional in this application; preserve generated database/DAO implementations if added.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Dao interface * { *; }
-keep @androidx.room.Entity class * { *; }
-keep class **_Impl { *; }
-dontwarn androidx.room.**

# RuStore Pay SDK entry points, callbacks and manifest-driven integration.
-keep class ru.rustore.sdk.pay.** { *; }
-dontwarn ru.rustore.sdk.pay.**
