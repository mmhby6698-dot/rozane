# Keep kotlinx.serialization generated serializers (release build is not minified by default).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

# --- R8 (release is minified since 2.0) ---
# Tink (via androidx.security-crypto) references compile-only annotations.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
# kotlinx.serialization
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class ir.roozaneh.app.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class ir.roozaneh.app.**$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ir.roozaneh.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
# Glance widget receivers / workers are referenced by name from the manifest (kept by AAPT).

# Alarm / reminder receivers and the ringing foreground service must survive R8.
-keep class ir.roozaneh.app.core.reminders.** { *; }
-keep class ir.roozaneh.app.core.focus.FocusService { *; }
