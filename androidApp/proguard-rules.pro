# ProGuard / R8 keep rules for SkillCircle release builds (#45).
# Safe to enable when setting isMinifyEnabled = true after running release smoke tests.

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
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

# Keep DTOs and models referenced by Supabase/Postgrest
-keep class com.skillcircle.backend.** { *; }
-keep class com.skillcircle.model.** { *; }

# Ktor / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn io.ktor.**
-keep class io.github.jan.supabase.** { *; }
