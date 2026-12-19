plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Firebase wuxuu shaqeynayaa kaliya marka google-services.json jiro.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val keystorePath: String? = System.getenv("KEYSTORE_PATH")

android {
    namespace = "com.kaftan.game"
    compileSdk = 34

    // C++ (JNI): runner-ka GitHub wuxuu horeyba u haystaa NDK; waxaan isticmaalaynaa kii ugu dambeeyay.
    val ndkHome: String? = System.getenv("ANDROID_NDK_LATEST_HOME")
    if (ndkHome != null && File(ndkHome).exists()) {
        ndkVersion = File(ndkHome).name
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    defaultConfig {
        applicationId = "com.kaftan.game"
        minSdk = 23 // Android 6.0 ilaa kuwa cusub
        targetSdk = 34
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 3
        versionName = "2.5"
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
        buildConfigField(
            "String",
            "REPO",
            "\"" + (System.getenv("GITHUB_REPOSITORY") ?: "muxsinmuuse/KAFTAN") + "\""
        )
    }

    // Furaha joogtada ah: update-ku wuxuu ku rakibmayaa kii hore adigoon unistall-garayn.
    signingConfigs {
        if (keystorePath != null) {
            create("kaftan") {
                storeFile = file(keystorePath)
                storeType = "pkcs12"
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("kaftan")
            }
        }
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")

    implementation(platform("com.google.firebase:firebase-bom:33.1.2"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
}
