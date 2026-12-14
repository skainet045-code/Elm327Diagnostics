#!/usr/bin/env bash
set -euo pipefail

if [[ ! -x ./gradlew ]]; then
  echo "Gradle Wrapper ./gradlew is missing." >&2
  exit 1
fi
if [[ ! -x "${ANDROID_HOME}/cmdline-tools/latest/bin/sdkmanager" ]]; then
  echo "Android SDK command-line tools were not installed." >&2
  exit 1
fi

echo "Android SDK: ${ANDROID_HOME}"
sdkmanager --list_installed | grep -E 'platforms;android-37.2|build-tools;37.0.0|platform-tools'
./gradlew --version
