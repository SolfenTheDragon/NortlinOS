// Generates the app's Baseline Profile on a connected watch or Wear emulator (API 33+):
//   ./gradlew :app:generateModernReleaseBaselineProfile
// The result lands in app/src/modernRelease/generated/baselineProfiles/ and is committed.
plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.nortlinos.wearos.baselineprofile"
    compileSdk = 37

    defaultConfig {
        minSdk = 30
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Must mirror the app's flavors so the test variants can pair with the app variants.
    flavorDimensions += "wearGen"
    productFlavors {
        create("legacy") { dimension = "wearGen"; minSdk = 30 }
        create("modern") { dimension = "wearGen"; minSdk = 33 }
    }

    targetProjectPath = ":app"
}

baselineProfile {
    // Use whichever device is plugged in rather than a Gradle-managed emulator: the journey
    // needs a signed-in server, which only a real setup has.
    useConnectedDevices = true
}

dependencies {
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.test.uiautomator:uiautomator:2.3.0")
    implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0")
}
