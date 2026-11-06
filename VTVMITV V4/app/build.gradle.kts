plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    // KHỚP VỚI CÂY THƯ MỤC CODE (com.xiaomi.vtvmitv) ĐỂ HẾT SẠCH LỖI CLASS R
    namespace = "com.xiaomi.vtvmitv"
    compileSdk = 35

    defaultConfig {
        // PACKAGE ĐỘC LẬP CÀI LÊN TIVI ĐỂ KHÔNG BỊ MIUI QUÉT GỠ APP
        applicationId = "com.voicevtv.mitv"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.26.10"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a")
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(11)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Media3 (ExoPlayer)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.ui)

    // Mạng, Ảnh & Cache
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.gson)

    // Hàng kênh màn hình chính Launcher
    implementation(libs.androidx.tvprovider)
}