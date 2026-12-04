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
        versionCode = 9
        resourceConfigurations += listOf("vi", "en")
        versionName = "1.8"
    }
    buildTypes {
        release {
            // Shrink: R8 removes unused code and resources
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Signed with the local debug key (author builds use his own ~/.android/debug.keystore)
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
