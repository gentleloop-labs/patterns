#!/usr/bin/env bash
# Flutter <-> native Android data round trip (the Phase 1 checkpoint).
#
# 1. Flutter writes fixture databases, backups and parity cases with the real Dart data layer
#    (apple/Fixtures/flutter/, shared with iOS).
# 2. The native data layer reads every fixture (JVM tests), then edits Flutter's database
#    through its repository and writes apple/Fixtures/android-out/: android.db,
#    android.expected.json and android-backup.zip.
# 3. Flutter reads what native wrote: opens the edited database, keeps writing to it, and
#    restores the native backup with its media.
#
# Run from anywhere: android-native/scripts/compat-check.sh
set -euo pipefail

repo="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$repo"

if [[ -z "${JAVA_HOME:-}" && -d /Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home ]]; then
  export JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
fi

echo "==> 1/3 Flutter writes fixtures"
PATTERNS_WRITE_NATIVE_FIXTURES=1 flutter test test/native_fixtures_test.dart \
  --plain-name 'Flutter -> native fixtures'
PATTERNS_WRITE_NATIVE_FIXTURES=1 flutter test test/native_l10n_fixture_test.dart

echo "==> 2/3 Native reads the fixtures, edits Flutter's database, writes android-out"
(cd android-native && ./gradlew --console=plain :core:data:testDebugUnitTest -PwriteAndroidOut --rerun)

# Flutter stamps the zip with the current time; keep the committed copy when only that changed.
if ! git diff --quiet -- apple/Fixtures/flutter/v10-backup.zip; then
  tmp="$(mktemp -d)"
  git show HEAD:apple/Fixtures/flutter/v10-backup.zip > "$tmp/old.zip"
  mkdir "$tmp/old" "$tmp/new"
  unzip -q "$tmp/old.zip" -d "$tmp/old"
  unzip -q apple/Fixtures/flutter/v10-backup.zip -d "$tmp/new"
  if diff -rq "$tmp/old" "$tmp/new" >/dev/null; then
    git checkout -- apple/Fixtures/flutter/v10-backup.zip
  fi
  rm -rf "$tmp"
fi

echo "==> 3/3 Flutter reads what native wrote"
flutter test test/native_android_fixtures_test.dart

echo "==> Android compatibility loop passed"
