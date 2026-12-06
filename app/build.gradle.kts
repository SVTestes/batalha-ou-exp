import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// No GitHub Actions: VERSION_CODE = github.run_number, VERSION_NAME = 1.0.<run_number>
val codigoVersao = (System.getenv("VERSION_CODE") ?: "1").toInt()
val nomeVersao = System.getenv("VERSION_NAME") ?: "1.0.$codigoVersao-dev"
val caminhoKeystore: String? = System.getenv("KEYSTORE_PATH")

android {
    namespace = "com.batalhaouexp.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.batalhaouexp.app"
        minSdk = 26
        targetSdk = 35
        versionCode = codigoVersao
        versionName = nomeVersao
        buildConfigField("String", "REPOSITORIO", "\"SVTestes/batalha-ou-exp\"")
    }

    signingConfigs {
        if (caminhoKeystore != null) {
            create("release") {
                storeFile = file(caminhoKeystore)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    // O data/pokemon.json do repositório vai embutido no APK como fallback.
    sourceSets {
        getByName("main") {
            assets.srcDirs("src/main/assets", "../data")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.05.00")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.lifecycle:lifecycle-service:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    // Fase 2: OCR no aparelho (modelo embutido, grátis e offline)
    implementation("com.google.mlkit:text-recognition:16.0.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
