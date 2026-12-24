plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.nacar.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.nacar.android"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("nacarVersionCode").orElse("29").get().toInt()
        versionName = providers.gradleProperty("nacarVersionName").orElse("0.1.29").get()
    }

    signingConfigs {
        create("nacarUpload") {
            storeFile = rootProject.file("keystore/nacar-upload.jks")
            storePassword = System.getenv("NACAR_STORE_PASSWORD")
            keyAlias = System.getenv("NACAR_KEY_ALIAS")
            keyPassword = System.getenv("NACAR_KEY_PASSWORD")
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("nacarUpload")
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":engine"))

    // Latest stable Compose BOM published in official Android documentation.
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
