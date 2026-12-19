import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val u2netpModel = layout.buildDirectory.file("generated/u2netp/u2netp.onnx")
val downloadU2netpModel by tasks.registering {
    outputs.file(u2netpModel)
    doLast {
        val output = u2netpModel.get().asFile
        output.parentFile.mkdirs()
        val url = uri("https://huggingface.co/Heliosoph/u2net-onnx/resolve/main/u2netp.onnx")
            .toURL()
        val connection = url.openConnection().apply {
            connectTimeout = 30_000
            readTimeout = 120_000
        }
        val bytes = connection.getInputStream().use { it.readBytes() }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { "%02x".format(it) }
        check(digest == "309c8469258dda742793dce0ebea8e6dd393174f89934733ecc8b14c76f4ddd8") {
            "U2NetP model checksum mismatch: $digest"
        }
        output.writeBytes(bytes)
        println("Verified U2NetP model: ${bytes.size} bytes, SHA-256 $digest")
    }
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
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/u2netp"))

    buildTypes {
        debug {
            manifestPlaceholders["allowCleartextTraffic"] = "true"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

tasks.named("preBuild").configure {
    dependsOn(downloadU2netpModel)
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

    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.19.2")
    implementation("com.google.mlkit:image-labeling:17.0.9")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.github.mwiede:jsch:0.2.19")
    implementation("commons-net:commons-net:3.11.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
