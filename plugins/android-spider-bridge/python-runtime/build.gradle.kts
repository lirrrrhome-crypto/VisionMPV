plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("com.chaquo.python")
}

android {
    namespace = "com.visionmpv.spiderbridge.python"
    compileSdk = 36

    defaultConfig {
        minSdk = 24
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

chaquopy {
    defaultConfig {
        val pyVer = (rootProject.findProperty("visionPythonVersion") as? String)
            ?: System.getenv("VISION_BRIDGE_PYTHON_VERSION")
            ?: "3.9"
        version = pyVer

        val customBuildPy = (rootProject.findProperty("visionBuildPython") as? String)
            ?: System.getenv("VISION_BRIDGE_BUILD_PYTHON")
        if (!customBuildPy.isNullOrBlank()) {
            buildPython(customBuildPy)
        }

        pip {
            install("requests==2.32.3")
            install("beautifulsoup4==4.12.3")
            install("lxml==5.3.0")
            install("pycryptodome==3.21.0")
            install("cachetools==5.5.0")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("com.google.code.gson:gson:2.11.0")
}
