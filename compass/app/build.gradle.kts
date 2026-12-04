plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.hung.compass"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.hung.compass"
        minSdk = 30
        targetSdk = 34
        versionCode = 11
        resourceConfigurations += listOf("vi", "en")
        versionName = "2.0"
    }
    // Official releases are signed with the author's key (keystore/release.keystore),
    // which is NOT in this repo. Without it, Gradle falls back to your local debug key,
    // so your build works but can't be installed over the official APK (uninstall first).
    val releaseKey = rootProject.file("keystore/release.keystore")
    signingConfigs {
        getByName("debug") {
            if (releaseKey.exists()) {
                storeFile = releaseKey
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            // Shrink: R8 removes unused code and resources
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Signed with the key above (see note) so updates install over older versions
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
