plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.stockyui.studio"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.stockyui.studio"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        debug {
            // The optional PC bridge currently uses HTTP on a trusted private LAN.
            manifestPlaceholders["allowCleartextTraffic"] = "true"
        }
        release {
            isMinifyEnabled = false
            // Production builds must use HTTPS for remote bridge connections.
            manifestPlaceholders["allowCleartextTraffic"] = "false"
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
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.5")

    // Offline AI background removal (100% free & open source)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.19.2")

    // EXIF/IPTC metadata preservation
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Free SFTP/FTPS uploaders for stock agencies
    implementation("com.github.mwiede:jsch:0.2.19")
    implementation("commons-net:commons-net:3.11.1")

    // Coroutines for non-blocking processing
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
