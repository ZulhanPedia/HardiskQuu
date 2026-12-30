import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val geminiKey: String = System.getenv("GEMINI_API_KEY")
    ?: localProps.getProperty("GEMINI_API_KEY", "")

val defaultWebhook: String = (System.getenv("WEBHOOK_URL")
    ?: localProps.getProperty("WEBHOOK_URL", "")).ifBlank { "https://script.google.com/macros/s/AKfycbwxyYRLXgekX340dC80m0CWW-HE2cG99dI68fUI-xIPrvCKwJhZ4HySK-7dyw2KYsJo9w/exec" }
val defaultSpreadsheetId: String = (System.getenv("SPREADSHEET_ID")
    ?: localProps.getProperty("SPREADSHEET_ID", "")).ifBlank { "1twY5qlRldHfMqFJ9fFpnQj6UsAsufcRs7JsZw-t1Jl8" }

android {
    namespace = "com.zulhanpedia.hardiskquu"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zulhanpedia.hardiskquu"
        minSdk = 29 // Android 10+
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiKey\"")
        buildConfigField("String", "DEFAULT_WEBHOOK_URL", "\"$defaultWebhook\"")
        buildConfigField("String", "DEFAULT_SPREADSHEET_ID", "\"$defaultSpreadsheetId\"")
        buildConfigField("String", "DEFAULT_SPREADSHEET_NAME", "\"HardiskQuu_Database\"")
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/*.kotlin_module",
                "META-INF/*.version",
                "DebugProbesKt.bin"
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
