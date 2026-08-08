# R8 runs in release builds. Everything below exists because something breaks
# only in release if it's missing.

# --- kotlinx.serialization ---------------------------------------------------
# Drive backup serialises DataSnapshot. R8 strips the generated serializers
# because they're only reached reflectively, so backup/restore fails in release
# while working perfectly in debug.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class com.devansh.cadence.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.devansh.cadence.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.devansh.cadence.data.**$$serializer { *; }

# --- Room --------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.paging.**

# --- Google Sign-In / Credential Manager -------------------------------------
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# --- OkHttp ------------------------------------------------------------------
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

# --- Keep crash traces readable ----------------------------------------------
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
