import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sadhin.karbar"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.sadhin.karbar"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "1.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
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
    implementation("androidx.core:core-ktx:1.12.0")
}

// Logo and developer photo are stored as base64 text; decode before AAPT runs.
for ((name, ext) in listOf("logo" to "jpg", "about" to "png", "wordmark" to "jpg")) {
    val b64 = file("../brand/$name.$ext.b64")
    if (b64.exists()) {
        val img = file("src/main/res/drawable-nodpi/$name.$ext")
        img.parentFile.mkdirs()
        img.writeBytes(Base64.getMimeDecoder().decode(b64.readText()))
    }
}
