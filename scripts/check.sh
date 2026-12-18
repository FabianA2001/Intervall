#!/usr/bin/env bash
# Lint, Unit-Tests und Debug-Build. Bricht bei jedem Fehler ab.
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
./gradlew lint testDebugUnitTest assembleDebug -q
echo "check: OK"
