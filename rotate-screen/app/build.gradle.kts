plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.hung.rotatetile"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.hung.rotatetile"
        minSdk = 30
        targetSdk = 34
        versionCode = 19
        resourceConfigurations += listOf("vi", "en")
        versionName = "3.2"
    }
    // Official releases are signed with the author's own key (keystore/xoay-man-hinh.keystore),
    // which is NOT in this repo. Without it, Gradle falls back to your local debug key,
    // so your build works but cannot be installed over the official APK (uninstall first).
    val releaseKey = rootProject.file("keystore/xoay-man-hinh.keystore")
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
dependencies {
    implementation("androidx.wear.tiles:tiles:1.4.1")
    implementation("androidx.wear.protolayout:protolayout:1.2.1")
    implementation("com.google.guava:guava:33.3.1-android")
}
