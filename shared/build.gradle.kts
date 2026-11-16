import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    sourceSets {
        androidMain.dependencies {
            val composeBom = project.dependencies.platform("androidx.compose:compose-bom:2024.10.01")
            api(composeBom)
            api("androidx.compose.ui:ui")
            api("androidx.compose.material3:material3")
            api("androidx.compose.ui:ui-tooling-preview")
            api("androidx.activity:activity-compose:1.9.3")
            api("androidx.core:core-ktx:1.15.0")
            api("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
            api("com.squareup.okhttp3:okhttp:4.12.0")
            api("io.coil-kt:coil-compose:2.7.0")
        }
    }
}

android {
    namespace = "com.muvo.shared"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
