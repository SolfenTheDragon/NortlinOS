plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.nortlinos.wearos"
    compileSdk = 37

    defaultConfig {
        // Matches the namespace and a domain we control. Changing this after a Play upload is
        // impossible, and it is also what scopes user data, so it is fixed here deliberately.
        applicationId = "com.nortlinos.wearos"
        // Floor shared by every flavor; the "modern" flavor raises it, see productFlavors below.
        minSdk = 30
        // Wear OS 6 is API 36. Google asks Wear apps to target it before uploading to Play; the
        // target-36 behavior changes (batched tile enter/leave events, granular health
        // permissions) touch nothing this app uses.
        targetSdk = 36
        // Overridable by the release workflow (-PversionCode=... -PversionName=...) so a tagged
        // CI build stamps the real release number without changing the local-dev default.
        // Each flavor derives its own code from this base, see productFlavors below.
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = project.findProperty("versionName") as String? ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Single switch for HTTP + self-signed certificate support; see gradle.properties.
        val allowInsecure =
            (project.findProperty("nortlinos.allowInsecureServers") as String?)?.toBoolean() ?: false
        buildConfigField("boolean", "ALLOW_INSECURE_SERVERS", allowInsecure.toString())
        manifestPlaceholders["usesCleartextTraffic"] = allowInsecure.toString()
    }

    flavorDimensions += "wearGen"
    // One codebase, two APKs sharing an applicationId. Google Play serves the highest versionCode
    // whose minSdk the watch satisfies, so "modern" must always carry the higher code. Wear OS 3
    // is API 30, Wear OS 4 is API 33.
    productFlavors {
        create("legacy") {
            dimension = "wearGen"
            minSdk = 30
            versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull()
                ?.let { it * 10 + 1 } ?: 1
        }
        create("modern") {
            dimension = "wearGen"
            minSdk = 33
            versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull()
                ?.let { it * 10 + 2 } ?: 2
        }
    }

    signingConfigs {
        create("release") {
            // Populated only when the release workflow decodes a keystore from secrets; a local
            // or CI build without these env vars falls back to an unsigned release APK.
            val storeFilePath = System.getenv("RELEASE_KEYSTORE_PATH")
            if (!storeFilePath.isNullOrBlank()) {
                storeFile = file(storeFilePath)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                // v2 alone satisfies minSdk 33, but v3 additionally allows rotating to a new
                // signing key later without orphaning existing installs.
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
                .takeIf { it.storeFile != null }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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

baselineProfile {
    // Generate on demand only (./gradlew :app:generateBaselineProfile); release builds use the
    // committed profile and never need a device.
    automaticGenerationDuringBuild = false
}

dependencies {
    baselineProfile(project(":baselineprofile"))
    // Core
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.3")
    implementation("androidx.activity:activity-compose:1.10.1")

    // Wear OS Compose
    implementation("androidx.wear.compose:compose-material3:1.7.0")
    implementation("androidx.wear.compose:compose-foundation:1.7.0")
    implementation("androidx.wear.compose:compose-navigation:1.7.0")
    implementation("androidx.wear:wear:1.4.0")
    implementation("androidx.wear.tiles:tiles:1.6.2")
    implementation("androidx.wear.protolayout:protolayout-material3:1.4.2")
    implementation("androidx.wear:wear-input:1.2.0")
    // Installs baseline-prof.txt on sideloaded / non-Play installs too.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    // Hands OAuth sign-in to the paired phone, the only path that works on browser-less watches.
    implementation("androidx.wear:wear-phone-interactions:1.0.1")

    // Compose
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ViewModel + coroutines
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.3")
    implementation("androidx.lifecycle:lifecycle-process:2.9.3")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Retrofit + OkHttp for API
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Media3 ExoPlayer for streaming/playback
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("androidx.media3:media3-common:1.11.1")
    implementation("androidx.media3:media3-datasource:1.11.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.11.1")

    // DataStore for persistence
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Room is the single source of truth for library, download, chapter and progress state.
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    // Dependency injection
    implementation("com.google.dagger:hilt-android:2.60.1")
    ksp("com.google.dagger:hilt-compiler:2.60.1")

    // Coil for images
    implementation("io.coil-kt:coil-compose:2.6.0")

    // WorkManager for downloads
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        // Qualifiers such as @ApplicationContext on constructor properties apply to the parameter
        // and the field, which is what Hilt expects.
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}
