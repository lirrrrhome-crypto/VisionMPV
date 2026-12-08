plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.visionmpv.spiderbridge"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.visionmpv.spiderbridge"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    flavorDimensions += "tier"
    productFlavors {
        create("full") {
            dimension = "tier"
            buildConfigField("boolean", "PYTHON_BUNDLED", "true")
        }
        create("lite") {
            dimension = "tier"
            applicationIdSuffix = ".lite"
            buildConfigField("boolean", "PYTHON_BUNDLED", "false")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Full flavor bundles the optional Chaquopy CPython module for .py spiders (3-in-1).
    // Lite flavor stays ~4-6 MiB with native .jar + QuickJS .js only.
    "fullImplementation"(project(":python-runtime"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Apache-2.0: QuickJS-NG engine for dynamic drpy / CatVod .js spiders (compileSdk 36 + Kotlin 2.3 compatible)
    implementation("io.github.dokar3:quickjs-kt:1.0.4")

    // BSD-3-Clause: Lightweight embedded HTTP server for Vision T4 Bridge v1
    implementation("org.nanohttpd:nanohttpd:2.3.1")

    // Apache-2.0 / MIT: Clean-room CatVod SDK & HTML/JSON/QR support
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jsoup:jsoup:1.18.3")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("com.google.zxing:core:3.5.4")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("io.github.dokar3:quickjs-kt-jvm:1.0.4")
    testImplementation("org.json:json:20240303")
}
