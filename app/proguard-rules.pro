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

# Android Main dispatcher is discovered through ServiceLoader by kotlinx-coroutines.
-keep class kotlinx.coroutines.internal.MainDispatcherFactory { *; }
-keep class kotlinx.coroutines.android.AndroidDispatcherFactory { public <init>(); }

# Application models are populated from bundled JSON catalogs and retained for
# release builds so future reflection/serializer-backed readers remain safe.
-keep class com.example.elmdiag.domain.PidDefinition { *; }
-keep class com.example.elmdiag.domain.DiagnosticProfile { *; }
-keep class com.example.elmdiag.domain.DiagnosticProfileParameter { *; }
-keep class com.example.elmdiag.domain.CustomPidDefinition { *; }
-keep class com.example.elmdiag.domain.ObdReading { *; }

# Preserve coroutine dispatchers, context elements and service-loaded factories.
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Bluetooth and USB transport providers may be loaded by Android framework APIs.
-keep class com.example.elmdiag.data.**Transport** { *; }
-keep class com.hoho.android.usbserial.** { *; }
-keep class android.bluetooth.** { *; }
