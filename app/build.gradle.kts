plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    // id("com.google.gms.google-services")  // 需要 google-services.json 才启用
    id("kotlin-kapt")
}

android {
    namespace = "com.cloudwatchhome"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    flavorDimensions.add("role")
    productFlavors {
        create("camera") {
            dimension = "role"
            applicationId = "com.cloudwatchhome.camera"
        }
        create("viewer") {
            dimension = "role"
            applicationId = "com.cloudwatchhome.viewer"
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
    // Kotlin
    implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.22")

    // AndroidX Core
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.50")
    kapt("com.google.dagger:hilt-compiler:2.50")

    // Networking
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // WebRTC
    implementation("io.getstream:stream-webrtc-android:1.1.1")

    // TFLite
    implementation("org.tensorflow:tensorflow-lite:2.14.0")

    // ZXing (QR code generation + scanning)
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    // RecyclerView (设备列表 / 告警列表)
    implementation("androidx.recyclerview:recyclerview:1.3.2")
}