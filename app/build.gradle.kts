plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.einkclock"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.einkclock"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.2.2-native"
    }

    signingConfigs {
        create("release") {
            storeFile = file("einkclock-release.jks")
            storePassword = "einkclock2026"
            keyAlias = "einkclock"
            keyPassword = "einkclock2026"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
