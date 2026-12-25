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
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":ui"))
    implementation(project(":linux-core"))
    implementation(project(":android-bridge"))
    implementation(project(":security-toolkit"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
}
