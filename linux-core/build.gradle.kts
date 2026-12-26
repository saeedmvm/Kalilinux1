plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.kalimobile.linux"
    compileSdk = 37
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.commons.compress)
    implementation(libs.xz)
    testImplementation(libs.junit)
}
