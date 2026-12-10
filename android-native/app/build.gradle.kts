import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization) // Navigation 3 keys, saved across recreation
}

// Same upload key as the Flutter app (android/key.properties, never committed),
// so the native build installs as an update over Flutter.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("../android/key.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val hasReleaseKeystore = listOf("keyAlias", "keyPassword", "storeFile", "storePassword")
    .all { !keystoreProperties.getProperty(it).isNullOrBlank() }

android {
    namespace = "com.maskedsyntax.patterns"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        // Must stay identical to the Flutter app.
        applicationId = "com.maskedsyntax.patterns"
        minSdk = 24
        targetSdk = 36
        // Flutter is at 67. Native starts at 100, leaving 68-99 for Flutter
        // hotfixes; a Flutter rollback build must use a code above native's.
        versionCode = 103
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        // The app's own languages (see res/xml/locales_config.xml). Without this, libraries'
        // pseudo-locales (en-XA, en-XC) ship too, and Android 7 picks en-XC for English,
        // so screen readers hear Google's test text for some built-in labels.
        localeFilters += listOf("en", "de", "es", "fr", "ja", "pt", "pt-rBR")
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKeystore) {
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                // As Flutter's android/app/build.gradle: relative to android/app, or absolute.
                storeFile = rootProject.file("../android/app").resolve(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
            }
        }
    }

    buildTypes {
        debug {
            // As in Flutter, only release builds send (consented) usage analytics.
            buildConfigField("String", "ANALYTICS_ENDPOINT", "\"\"")
        }
        release {
            buildConfigField("String", "ANALYTICS_ENDPOINT", "\"https://patterns-analytics.maskedsyntax.workers.dev\"")
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release") else null
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        // java.time on Android 7.x (minSdk 24), as the Flutter app does.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // The language can change inside the app, so every language's resources must be in
    // the install, not in Play's per-language splits.
    bundle {
        language { enableSplit = false }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(project(":core:data"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.haze)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.navigation.suite)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.play.billing)
    implementation(libs.play.review)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
