plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.kalimobile.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.kalimobile.app"
        minSdk = 29
        // Revisit in Phase 3: executing RootFS binaries is restricted for targetSdk >= 29.
        targetSdk = 36
        versionCode = 17
        versionName = "1.3.0"
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Present only in CI, from the repository secrets (docs/SIGNING.md).
        System.getenv("SIGNING_KEYSTORE")?.let { path ->
            create("release") {
                storeFile = file(path)
                storeType = "PKCS12"
                storePassword = System.getenv("SIGNING_PASSWORD")
                keyAlias = "kali"
                keyPassword = System.getenv("SIGNING_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            // R8 stays off until a minified build has been tested on real devices.
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // PRoot must be extracted to nativeLibraryDir to be executable.
    packaging {
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += "**/*.so"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val fetchProot by tasks.registering(Exec::class) {
    val script = rootProject.file("scripts/fetch_proot.py")
    val output = file("src/main/jniLibs")
    inputs.file(script)
    outputs.dir(output)
    commandLine("python3", script.absolutePath, "--out", output.absolutePath)
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(fetchProot) }

dependencies {
    implementation(project(":core"))
    implementation(project(":ui"))
    implementation(project(":linux-core"))
    implementation(project(":desktop"))
    implementation(project(":android-bridge"))
    implementation(project(":security-toolkit"))
    implementation(project(":terminal-view"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.androidx.activity.compose)
}
