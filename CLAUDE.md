# Intervall

Privater Android-Intervall-Timer (Kotlin, Jetpack Compose) für ein Xiaomi POCO X8 Pro (HyperOS, Android 16).

- **Maßgeblich ist `docs/SPEC.md`.** Umsetzung erfolgt Meilenstein für Meilenstein (Abschnitt 13), je ein Commit auf `master`, kein Push ohne Rückfrage.
- Eigene Entscheidungen bei Unklarheiten kurz in `docs/DECISIONS.md` festhalten.
- Alter Code liegt im Branch `origin/Backup`.
- Release-Keystore liegt außerhalb des Repos (`~/.android/intervall-release.jks`, Zugangsdaten in `~/.gradle/gradle.properties`); nie committen.
- UI-Texte nur auf Deutsch.

## Umgebung

```sh
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator
```

## Befehle

- Prüfen: `scripts/check.sh` (Lint, Unit-Tests, Debug-Build; bricht bei Fehlern ab)
- Emulator (headless): `emulator -avd intervall_api36 -no-window -no-audio -no-snapshot -gpu swiftshader_indirect &`, dann `adb wait-for-device`
- UI-Tests: `./gradlew connectedDebugAndroidTest` (Emulator muss laufen)
- APK für das Handy: `scripts/build-apk.sh` → `dist/` und Windows-Downloads
