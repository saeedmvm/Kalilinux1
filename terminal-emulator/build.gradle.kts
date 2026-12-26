plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.termux.terminal"
    compileSdk = 37
    defaultConfig {
        minSdk = 29
        externalNativeBuild {
            ndkBuild { cFlags += listOf("-std=c11", "-Os", "-fno-stack-protector") }
        }
    }
    externalNativeBuild {
        ndkBuild { path = file("src/main/jni/Android.mk") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Third-party code kept as released upstream.
    lint { abortOnError = false }
}

dependencies {
    implementation(libs.androidx.annotation)
}
