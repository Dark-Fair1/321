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

    // слух: Vosk из локального файла (скачивает workflow)
    implementation(files("libs/vosk-android.aar"))

    // голос: sherpa-onnx из локального файла (скачивает workflow)
    implementation(files("libs/sherpa-onnx.aar"))

    // чтение учебников: Tesseract (офлайн, русский) — он из репозитория находился нормально
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")

    // интернет-запросы
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
