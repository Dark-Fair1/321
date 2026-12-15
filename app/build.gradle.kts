plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.astra.assistant"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.astra.assistant"
        minSdk = 24
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }

    buildTypes {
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

    // слух: офлайн-распознавание Vosk (реальная версия из Maven Central)
    implementation("com.alphacephei:vosk-android:0.3.50")

    // голос: Piper через sherpa-onnx (официальный артефакт в Maven Central)
    implementation("com.k2fsa.sherpa.onnx:sherpa-onnx-android:1.10.30")

    // чтение учебников: Tesseract (офлайн, русский)
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")

    // интернет-запросы
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
