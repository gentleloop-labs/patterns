plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.sqldelight)
}

/** Copies Flutter's ARB files (and nothing else from lib/l10n) into assets/l10n. */
abstract class CopyArbFiles : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val arbFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val target = outputDir.get().asFile.resolve("l10n")
        target.deleteRecursively()
        target.mkdirs()
        arbFiles.forEach { it.copyTo(target.resolve(it.name)) }
    }
}

val copyArbFiles = tasks.register<CopyArbFiles>("copyArbFiles") {
    arbFiles.from(rootProject.fileTree("../lib/l10n") { include("*.arb") })
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyArbFiles, CopyArbFiles::outputDir)
    }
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

    // FlutterPreferences logs through android.util.Log; JVM tests get no-op defaults.
    testOptions.unitTests.isReturnDefaultValues = true
    testOptions.unitTests.all {
        it.systemProperty("fixturesDir", rootProject.file("../apple/Fixtures/flutter").absolutePath)
        it.systemProperty("arbDir", rootProject.file("../lib/l10n").absolutePath)
        // The tests read these folders through system properties, which Gradle can't see; declare
        // them so a changed translation or fixture reruns the tests instead of reusing old results.
        it.inputs.files(rootProject.fileTree("../lib/l10n") { include("*.arb") }).withPropertyName("arbFiles")
        it.inputs.dir(rootProject.file("../apple/Fixtures/flutter")).withPropertyName("flutterFixtures")
        // scripts/compat-check.sh: -PwriteAndroidOut writes files for Flutter to read back.
        it.systemProperty("androidOutDir", rootProject.file("../apple/Fixtures/android-out").absolutePath)
        it.systemProperty("writeAndroidOut", providers.gradleProperty("writeAndroidOut").isPresent.toString())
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
    api(libs.kotlinx.serialization.json) // journal formatting (DeltaOp attributes) is JSON

    testImplementation(libs.junit)
    testImplementation(libs.sqldelight.jdbc.driver)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
