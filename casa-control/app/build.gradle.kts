plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

android {
    namespace = "ar.patorod.casacontrol"
    compileSdk = 35

    defaultConfig {
        applicationId = "ar.patorod.casacontrol"
        // El Galaxy A13 trae Android 13 (API 33); dejamos margen hacia atrás.
        minSdk = 29
        targetSdk = 35
        // En GitHub Actions se pasan -PcasaVersionCode y -PcasaVersionName (número de corrida).
        versionCode = (project.findProperty("casaVersionCode") as String?)?.toInt() ?: 1
        versionName = (project.findProperty("casaVersionName") as String?) ?: "0.2.0-local"
        // Repo público de donde la app baja sus actualizaciones (sección Releases).
        buildConfigField("String", "UPDATE_REPO", "\"1PatoRod/1PatoRod\"")
    }

    // Clave de firma: SIEMPRE la misma, si no Android rechaza las actualizaciones.
    // Viene de variables de entorno (en GitHub, de los secretos del repo). Nunca se sube al repo.
    signingConfigs {
        create("release") {
            val path = System.getenv("CASA_KEYSTORE_PATH")
            if (path != null) {
                storeFile = file(path)
                storePassword = System.getenv("CASA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CASA_KEY_ALIAS")
                keyPassword = System.getenv("CASA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (System.getenv("CASA_KEYSTORE_PATH") != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.06.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    testImplementation("junit:junit:4.13.2")
}
