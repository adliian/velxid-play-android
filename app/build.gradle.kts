plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "id.web.velxid.play"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.web.velxid.play"
        minSdk = 26
        targetSdk = 35
        versionCode = 10200
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        getByName("debug") {
            val envKeystore = System.getenv("VELXID_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
            val keystoreFile = envKeystore?.let(::file) ?: file("velxid-debug.keystore")
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = System.getenv("VELXID_KEYSTORE_PASSWORD")
                    ?.takeIf { it.isNotBlank() } ?: "android"
                keyAlias = System.getenv("VELXID_KEY_ALIAS")
                    ?.takeIf { it.isNotBlank() } ?: "androiddebugkey"
                keyPassword = System.getenv("VELXID_KEY_PASSWORD")
                    ?.takeIf { it.isNotBlank() } ?: "android"
            }
        }

        val releasePath = System.getenv("VELXID_RELEASE_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
        if (releasePath != null && file(releasePath).exists()) {
            create("release") {
                storeFile = file(releasePath)
                storePassword = System.getenv("VELXID_RELEASE_KEYSTORE_PASSWORD")
                    ?: System.getenv("VELXID_KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("VELXID_RELEASE_KEY_ALIAS")
                    ?: System.getenv("VELXID_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("VELXID_RELEASE_KEY_PASSWORD")
                    ?: System.getenv("VELXID_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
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
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.datastore:datastore-preferences:1.1.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
