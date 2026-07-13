#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"

./scripts/check_architecture.sh
./gradlew --no-daemon allTests \
  :composeApp:assembleDebug \
  :composeApp:assembleRelease \
  :composeApp:compileKotlinIosSimulatorArm64

if [[ "$(uname -s)" == "Darwin" ]] && command -v xcodebuild >/dev/null 2>&1; then
  xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator \
    -configuration Debug -derivedDataPath build/xcode-debug CODE_SIGNING_ALLOWED=NO build
  xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator \
    -configuration Release -derivedDataPath build/xcode-release CODE_SIGNING_ALLOWED=NO build
fi
