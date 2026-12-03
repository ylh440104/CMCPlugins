plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.cmc.plugin.seedmap"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
    }

    sourceSets["main"].java.srcDirs("src/main/java", "stubs")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = false
    }
}