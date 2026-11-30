plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.zyven.kingofkings"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.zyven.kingofkings"
        minSdk = 24
        targetSdk = 34
        // Her GitHub derlemesinde numara artar; Android bunu "güncelleme" olarak görür.
        versionCode = 100 + (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0)
        versionName = "0.2.0"
    }

    signingConfigs {
        // Sabit imza: tüm sürümler aynı anahtarla imzalanır, böylece üstüne kurulunca ilerleme silinmez.
        create("kk") {
            storeFile = file("kk-signing.jks")
            storePassword = "kingofkings"
            keyAlias = "kk"
            keyPassword = "kingofkings"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("kk")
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
}
