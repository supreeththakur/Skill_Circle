import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

// Enable Firebase Cloud Messaging configuration automatically when google-services.json
// is placed under androidApp/ (kept optional so CI and unconfigured local builds succeed).
if (file("google-services.json").isFile) {
    apply(plugin = "com.google.gms.google-services")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun releaseSecret(envName: String, localKey: String): String? =
    providers.environmentVariable(envName).orNull?.trim()?.takeIf { it.isNotEmpty() }
        ?: localProps.getProperty(localKey)?.trim()?.takeIf { it.isNotEmpty() }

fun releaseFlag(propName: String, envName: String): Boolean =
    (providers.gradleProperty(propName).orNull ?: providers.environmentVariable(envName).orNull)
        ?.trim()
        ?.equals("true", ignoreCase = true) == true

val releaseKeystorePath: String? =
    releaseSecret("SKILLCIRCLE_KEYSTORE_PATH", "signing.storeFile")
val releaseKeystorePassword: String? =
    releaseSecret("SKILLCIRCLE_KEYSTORE_PASSWORD", "signing.storePassword")
val releaseKeyAlias: String? =
    releaseSecret("SKILLCIRCLE_KEY_ALIAS", "signing.keyAlias")
val releaseKeyPassword: String? =
    releaseSecret("SKILLCIRCLE_KEY_PASSWORD", "signing.keyPassword")

val signingEntries = mapOf(
    "SKILLCIRCLE_KEYSTORE_PATH / signing.storeFile" to releaseKeystorePath,
    "SKILLCIRCLE_KEYSTORE_PASSWORD / signing.storePassword" to releaseKeystorePassword,
    "SKILLCIRCLE_KEY_ALIAS / signing.keyAlias" to releaseKeyAlias,
    "SKILLCIRCLE_KEY_PASSWORD / signing.keyPassword" to releaseKeyPassword
)
val missingSigningKeys = signingEntries.filterValues { it == null }.keys
val hasAnyReleaseSigning = missingSigningKeys.size < signingEntries.size
val hasReleaseSigning = missingSigningKeys.isEmpty()
val requireReleaseSigning = releaseFlag("requireReleaseSigning", "SKILLCIRCLE_REQUIRE_SIGNING")
val enableReleaseShrinking = releaseFlag("enableReleaseShrinking", "SKILLCIRCLE_ENABLE_SHRINKING")

if (hasAnyReleaseSigning && !hasReleaseSigning) {
    throw GradleException(
        "Incomplete Android release signing configuration. Missing: ${missingSigningKeys.joinToString(", ")}. " +
            "Provide all four values via CI environment variables or local.properties (never commit secrets)."
    )
}

if (requireReleaseSigning && !hasReleaseSigning) {
    throw GradleException(
        "Android release signing is required (-PrequireReleaseSigning=true or SKILLCIRCLE_REQUIRE_SIGNING=true), " +
            "but no signing configuration was found. See docs/RELEASE_CHECKLIST.md."
    )
}

val releaseKeystoreFile = releaseKeystorePath?.let { rootProject.file(it) }
if (hasReleaseSigning && releaseKeystoreFile != null && !releaseKeystoreFile.isFile) {
    throw GradleException(
        "Configured Android release keystore file does not exist: ${releaseKeystoreFile.path}. " +
            "Check SKILLCIRCLE_KEYSTORE_PATH or signing.storeFile in local.properties."
    )
}

android {
    namespace = "com.skillcircle.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.skillcircle.app"
        minSdk = 24
        targetSdk = 35
        // Kept in sync with README v2.0.0 release (#38) and iOS MARKETING_VERSION.
        versionCode = 2
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning && releaseKeystoreFile != null) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        release {
            isDebuggable = false
            // Kept false by default until a signed shrunk APK passes the full Supabase, Ktor,
            // Compose, and Haze reflection/serialization smoke test on device (#45).
            // Test opt-in with: ./gradlew :androidApp:assembleRelease -PenableReleaseShrinking=true
            isMinifyEnabled = enableReleaseShrinking
            isShrinkResources = enableReleaseShrinking
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment)
    implementation(libs.firebase.messaging)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
