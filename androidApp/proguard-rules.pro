# ProGuard / R8 keep rules for SkillCircle release builds (#45).
# Used when testing shrinking via:
#   ./gradlew :androidApp:assembleRelease -PenableReleaseShrinking=true
# Resource shrinker keep rules live in androidApp/src/main/res/raw/keep.xml.

# Preserve attributes needed by kotlinx.serialization, reflection, and R8 mapping deobfuscation
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlinx Serialization
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.skillcircle.**$$serializer { *; }
-keepclassmembers class com.skillcircle.** {
    *** Companion;
}
-keepclasseswithmembers class com.skillcircle.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep DTOs and models referenced by Supabase Auth / Postgrest / Realtime / Storage
-keep class com.skillcircle.backend.** { *; }
-keep class com.skillcircle.model.** { *; }

# Keep Supabase SDK internals and UserSession serializer used by AppStorageSessionManager
-keep class io.github.jan.supabase.** { *; }

# Ktor / OkHttp optional platform dependencies
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn io.ktor.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
