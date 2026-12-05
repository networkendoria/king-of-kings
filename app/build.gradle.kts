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
        versionName = "0.10.0"
    }

    // Sabit imza: anahtar repoda tutulmaz. GitHub Secret'tan (KK_KEYSTORE_B64) iş akışında app/kk-signing.jks olarak yazılır.
    // Dosya yoksa (yerel/yedek) standart debug imzası kullanılır.
    val kkKeystore = file("kk-signing.jks")
    if (kkKeystore.exists()) {
        signingConfigs {
            create("kk") {
                storeFile = kkKeystore
                storePassword = System.getenv("KK_PASS")
                keyAlias = "kk"
                keyPassword = System.getenv("KK_PASS")
            }
        }
    }

    buildTypes {
        debug {
            if (kkKeystore.exists()) signingConfig = signingConfigs.getByName("kk")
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
