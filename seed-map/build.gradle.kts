plugins {
    id("com.android.library")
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
}