plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.dopravniprehled"
    compileSdk = 35

    // Stálý podpisový klíč ze GitHub Secrets: díky němu jde nová verze nainstalovat přes starou.
    // Workflow obnoví soubor app/dopravni.jks z KEYSTORE_BASE64, heslo jde z prostředí.
    signingConfigs {
        create("shared") {
            storeFile = file("dopravni.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
            keyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "dopravni"
            keyPassword = System.getenv("KEY_PASSWORD") ?: ""
        }
    }

    defaultConfig {
        applicationId = "com.example.dopravniprehled"
        minSdk = 26
        targetSdk = 35
        // Každý běh na GitHubu zvýší číslo verze, aby Android přijal aktualizaci.
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0.${versionCode}"

        val tomtomKey = (project.findProperty("TOMTOM_KEY") as String?) ?: ""
        buildConfigField("String", "TOMTOM_KEY", "\"$tomtomKey\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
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
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.2")
    implementation("androidx.work:work-runtime:2.9.1")
    implementation("com.google.android.material:material:1.12.0")
}
