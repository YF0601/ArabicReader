plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.elder.arabicreader"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.elder.arabicreader"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

    // 模型文件较大，禁止 aapt 压缩，否则 Android AssetManager 无法读取 >1MB 的文件
    androidResources {
        noCompress += listOf("onnx", "traineddata", "txt", "json")
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.02")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // 离线 TTS (sherpa-onnx)
    // 锁定 v1.13.5：该版本 Piper 模型仍通过 dataDir(espeak-ng-data) 做音素化，
    // v2.x 起 dataDir 被废弃，需额外集成 piper-phonemize，故不用。
    implementation("com.github.k2-fsa.sherpa-onnx:sherpa-onnx:v1.13.5")

    // 离线 OCR (tesseract4android, 基于 Tesseract 5.5.1)
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
}
