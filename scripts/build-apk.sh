#!/usr/bin/env bash
# Prüft, baut die signierte Release-APK und legt sie in dist/ sowie im
# Windows-Downloads-Ordner ab.
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"

if [[ ! -f "$HOME/.android/intervall-release.jks" ]]; then
    scripts/create-keystore.sh
fi

./gradlew clean lint testDebugUnitTest assembleRelease

VERSION="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)"
APK="app/build/outputs/apk/release/app-release.apk"
OUT="dist/Intervall-$VERSION.apk"
mkdir -p dist
cp "$APK" "$OUT"
echo "APK: $OUT"

WIN_DOWNLOADS="/mnt/c/Users/fabia/Downloads"
if [[ -d "$WIN_DOWNLOADS" ]]; then
    cp "$OUT" "$WIN_DOWNLOADS/"
    echo "Kopiert nach: $WIN_DOWNLOADS/$(basename "$OUT")"
fi
