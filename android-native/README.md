# Patterns for Android (native)

The native Kotlin + Jetpack Compose (Material 3) rewrite of the Android app. It is
being built on the `android/native` branch next to the Flutter app and will replace
`android/` once it has shipped and proven stable. The plan is in
[`../android-migration.md`](../android-migration.md).

The app installs as an update over the Flutter app (same application ID
`com.maskedsyntax.patterns`, same upload key) and opens the Flutter app's data in place.

## Build

Requirements: Android SDK, and **JDK 21** for Gradle (Android Studio's bundled JDK also
works). Newer JDKs such as 25 or 27 can fail in the Android Gradle Plugin's JDK image step.

```sh
cd android-native
export JAVA_HOME=$(/usr/libexec/java_home -v 21)   # if your default JDK is newer
./gradlew :app:assembleDebug                         # debug APK
./gradlew :core:data:testDebugUnitTest               # JVM tests against the Flutter fixtures
./gradlew :core:data:connectedDebugAndroidTest       # same checks on a device or emulator
./gradlew :app:lintDebug
```

Release builds read `../android/key.properties`, the same file the Flutter build uses.

## Modules

| Module | What it is |
| --- | --- |
| `app` | Compose UI and Android integrations |
| `core/data` | Database (SQLDelight), and later preferences, materials and backups. No UI code, so a Wear OS app can reuse it |

## Data compatibility rules

- `core/data/src/main/sqldelight/.../*.sq` are Flutter's `CREATE TABLE` statements copied
  verbatim from `lib/database/db_helper.dart`; `migrations/1.sqm` to `9.sqm` are its
  `_onUpgrade` steps. Never edit them for 2.0: the schema stays at v10 so a Flutter build
  can still be installed over native.
- The database lives at `filesDir/patterns.db` (confirmed on a device running the Flutter
  app), in rollback-journal mode, as Flutter left it.
- A file with a version above 10 is never opened for writing; the app asks the person to
  update.
- Android's default corruption handler deletes the database file. The opener replaces it,
  as sqflite does, so a damaged file is always kept.
- Tests read the files the real Flutter code wrote, in `../apple/Fixtures/flutter/`, shared
  with the iOS tests.

## Versions

versionCode starts at 100 (Flutter is at 67). Codes 68 to 99 stay free for Flutter
hotfixes; a Flutter rollback build after native ships must use a code above native's.
