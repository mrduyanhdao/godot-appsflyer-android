plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

val pluginName = "AppsFlyer"
val pluginVersion = "1.0.0"

android {
    namespace = "com.point1studio.appsflyer"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        manifestPlaceholders["pluginName"] = pluginName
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
    // Godot Engine library — provided at build time
    compileOnly(fileTree("libs") { include("*.aar", "*.jar") })

    // AppsFlyer SDK
    implementation("com.appsflyer:af-android-sdk:6.17.6")

    // Install referrer for attribution accuracy
    implementation("com.android.installreferrer:installreferrer:2.2")

    // AppSet ID (optional, SDK 6.17.0+)
    implementation("com.google.android.gms:play-services-appset:16.1.0")
}

// Copy the built AAR + .gdap into export_scripts_template/ for easy drop-in
val copyExportFiles by tasks.registering(Copy::class) {
    description = "Copies the release AAR and .gdap to export_scripts_template/"

    dependsOn("assembleRelease")

    // AAR
    from(layout.buildDirectory.dir("outputs/aar")) {
        include("plugin-release.aar")
        rename("plugin-release.aar", "$pluginName.aar")
    }

    // .gdap descriptor
    from("export_scripts_template") {
        include("$pluginName.gdap")
    }

    into(layout.buildDirectory.dir("export"))
}
