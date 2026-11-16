plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.muvo.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.muvo.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        // ID de cliente OAuth (tipo Web) do Google Cloud, de gradle.properties (local) ou -PgoogleWebClientId=... Vazio = sem "Entrar com o Google".
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${project.findProperty("googleWebClientId") ?: ""}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Chave de upload da Play Store: fica fora do repositório (em ~/.gradle/gradle.properties).
    // Sem ela o build de release sai sem assinatura (serve para conferir o app, não para publicar).
    val chaveUpload = project.findProperty("MUVO_UPLOAD_STORE_FILE") as String?
    signingConfigs {
        if (!chaveUpload.isNullOrBlank()) {
            create("upload") {
                storeFile = file(chaveUpload)
                storePassword = project.property("MUVO_UPLOAD_STORE_PASSWORD") as String
                keyAlias = project.property("MUVO_UPLOAD_KEY_ALIAS") as String
                keyPassword = project.property("MUVO_UPLOAD_KEY_PASSWORD") as String
            }
        }
    }

    buildTypes {
        release {
            // R8: encolhe e ofusca o código. As regras que protegem o que usa reflexão estão em proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("upload")?.let { signingConfig = it }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.9.3")
}
