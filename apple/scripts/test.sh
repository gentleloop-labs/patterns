#!/bin/bash
# Runs the iOS tests without the stalls seen from plain `xcodebuild test`:
#
# - No sysdiagnose on failure. xcodebuild collects one by default when a test
#   fails, which takes minutes and looks like a hang.
# - Every test has a time limit (UI tests walk many screens, so it is generous).
# - The whole run has a time limit too.
#
# Usage: apple/scripts/test.sh <simulator id> [-only-testing:Target/Class ...]
# Example: apple/scripts/test.sh 4D4F3FD7-D81D-42AA-BCCC-2BE40C504CF0 -only-testing:PatternsAppTests
set -euo pipefail
cd "$(dirname "$0")/.."

device="${1:?simulator id}"
shift

timeout "${PATTERNS_TEST_TIMEOUT:-2400}" xcodebuild test \
  -project Patterns.xcodeproj -scheme Patterns \
  -destination "id=$device" \
  -collect-test-diagnostics never \
  -test-timeouts-enabled YES \
  -default-test-execution-time-allowance 120 \
  -maximum-test-execution-time-allowance 900 \
  "$@"
