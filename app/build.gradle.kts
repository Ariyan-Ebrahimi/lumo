import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.lumo.video"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lumo.video"
        // 29+: scoped storage (screenshots without a write permission) and system thumbnails.
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "2.0.0"
        // libVLC ships native code per CPU; the target phones are all 64-bit ARM.
        ndk { abiFilters += "arm64-v8a" }
    }

    buildTypes {
        release {
            // Signed with the debug key so it installs over debug builds and keeps app data.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        // yt-dlp's bundled Python must be unpacked on install to run.
        jniLibs { useLegacyPackaging = true }
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)

    // VLC's engine, for VLC's player features (delays, aspect modes, codecs, subtitles).
    implementation("org.videolan.android:libvlc-all:3.7.7")
    // Media session only (notification, headset buttons); playback itself is libVLC.
    implementation(libs.media3.session)
    implementation(libs.coil.compose)
    // Fingerprint / face unlock for the private vault.
    implementation("androidx.biometric:biometric:1.1.0")
    // AI subtitles: Vosk offline speech recognition + ML Kit on-device translation.
    implementation("com.alphacephei:vosk-android:0.3.47@aar")
    implementation("net.java.dev.jna:jna:5.13.0@aar")
    implementation("com.google.mlkit:translate:17.0.3")
    // Instagram / TikTok downloader: yt-dlp (with ffmpeg to merge video and audio streams).
    implementation("io.github.junkfood02.youtubedl-android:library:0.18.1")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1")

    testImplementation("junit:junit:4.13.2")
}
