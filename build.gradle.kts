plugins {
    id("com.android.library") version "9.3.0" apply false
}

tasks.register("printPlugins") {
    val modules = listOf("seed-map")
    doLast {
        modules.forEach { println("PLUGIN:$it") }
    }
}