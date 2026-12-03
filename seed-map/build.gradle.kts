plugins {
    id("com.android.library")
}

android {
    namespace = "com.cmc.plugin.seedmap"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

tasks.register<Copy>("copyRuntimeLibs") {
    from(configurations.named("releaseRuntimeClasspath"))
    into(layout.buildDirectory.dir("plugin-libs"))
}
