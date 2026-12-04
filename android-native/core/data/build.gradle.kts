plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.sqldelight)
}

android {
    namespace = "com.maskedsyntax.patterns.data"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        // java.time on Android 7.x (minSdk 24), as the Flutter app does.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Instrumented tests read the same Flutter-written fixture files as the
    // iOS tests, straight from the shared folder (no copies).
    sourceSets.getByName("androidTest").assets.directories.add(
        rootProject.file("../apple/Fixtures/flutter").path,
    )
    // Android-only fixtures (e.g. FlutterSharedPreferences.xml captured from a device).
    sourceSets.getByName("androidTest").assets.directories.add("src/test/resources")

    testOptions.unitTests.all {
        it.systemProperty("fixturesDir", rootProject.file("../apple/Fixtures/flutter").absolutePath)
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

sqldelight {
    databases {
        create("PatternsDatabase") {
            packageName.set("com.maskedsyntax.patterns.data.db")
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    api(libs.sqldelight.android.driver)
    api(libs.sqldelight.coroutines)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.sqldelight.jdbc.driver)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
