import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

val releaseKeystorePath: String? =
    System.getenv("SKILLCIRCLE_KEYSTORE_PATH") ?: localProps.getProperty("signing.storeFile")
val releaseKeystorePassword: String? =
    System.getenv("SKILLCIRCLE_KEYSTORE_PASSWORD") ?: localProps.getProperty("signing.storePassword")
val releaseKeyAlias: String? =
    System.getenv("SKILLCIRCLE_KEY_ALIAS") ?: localProps.getProperty("signing.keyAlias")
val releaseKeyPassword: String? =
    System.getenv("SKILLCIRCLE_KEY_PASSWORD") ?: localProps.getProperty("signing.keyPassword")
val hasReleaseSigning =
    !releaseKeystorePath.isNullOrBlank() &&
        !releaseKeystorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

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
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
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
            // Keep shrinking opt-in until verified on device with full Supabase/Ktor reflection smoke test (#45).
            isMinifyEnabled = false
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

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
