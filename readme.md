# Intervall

Privater Intervall-Timer für Android (Kotlin, Jetpack Compose), gebaut für ein Xiaomi POCO X8 Pro mit HyperOS.
Läuft zuverlässig im Hintergrund – auch bei ausgeschaltetem Display – mit Ton bei jedem Phasenwechsel.

<p>
  <img src="docs/screenshots/start.jpg" alt="Startbildschirm mit Schnellstart und Editor" width="220">
  <img src="docs/screenshots/timer.jpg" alt="Laufender Timer in der Pausenphase" width="220">
  <img src="docs/screenshots/profile.jpg" alt="Profilliste" width="220">
</p>

## Funktionen

- **Workout-Editor**: Aufwärmen, Intervall, Pause, Anzahl, Sätze mit Satzpause, Auslaufen. ± zum Tippen oder Gedrückthalten, Antippen des Werts für direkte Eingabe. Eigene Namen statt „Intervall“/„Pause“ (z. B. „Sprint“/„Gehen“).
- **Profile**: speichern, aktualisieren, umbenennen, duplizieren, als Favorit markieren, per Wischen löschen (mit Rückgängig).
- **Schnellstart**: „Zuletzt“-Karte und Favoriten direkt auf dem Startbildschirm; App-Shortcuts beim langen Drücken auf das Icon.
- **Timer**: ganzer Bildschirm in der Phasenfarbe, Fortschrittsring, Runde/Satz, nächste Phase, Gesamtrestzeit. Vorherige/nächste Phase, Pause, +10 s.
- **Hintergrund**: Foreground Service mit WakeLock, Benachrichtigung mit Countdown und Pause/Nächste/Stopp (auch auf dem Sperrbildschirm), ab Android 16 mit Phasen-Fortschrittsbalken.
- **Bild-im-Bild**: geht automatisch an, wenn man die App während eines Workouts verlässt.

  <img src="docs/screenshots/pip.jpg" alt="Timer im Bild-im-Bild-Fenster" width="300">

- **Ton**: Signalton bei jedem Phasenwechsel über die Medienlautstärke; laufende Musik wird kurz leiser, nicht pausiert.

## Auf dem Handy installieren

1. APK bauen (siehe unten). Sie liegt danach in `dist/` und unter Windows in `Downloads`.
2. Die APK aufs Handy kopieren (USB, Cloud, Mail an sich selbst …) und dort öffnen. Beim ersten Mal „Installation aus unbekannten Quellen“ für die verwendete App erlauben.
3. Die alte App (`com.intervall`) kann deinstalliert werden – die neue hat eine eigene ID und läuft unabhängig davon.
4. Beim ersten Start eines Workouts:
   - Benachrichtigungen **erlauben**.
   - Im Hinweis „Einstellungen öffnen“ tippen und die Akku-Optimierung für Intervall **deaktivieren**.
5. Zusätzlich für HyperOS (Einstellungen → Apps → Intervall), alternativ in der App unter *Einstellungen → Autostart & Energiesparmodus*:
   - **Autostart** erlauben.
   - **Energiesparmodus → Keine Einschränkungen**.
   - Optional in der App-Übersicht (Recents) Intervall nach unten ziehen und **sperren**.

Updates: neue APK einfach drüber installieren. Das funktioniert, solange der Signierschlüssel `~/.android/intervall-release.jks` gleich bleibt – **diese Datei sichern**.

## Entwicklung

Voraussetzungen (unter WSL bereits eingerichtet): JDK 21, Android SDK in `~/Android/Sdk`.

```sh
scripts/check.sh        # Lint, Unit-Tests, Debug-Build
scripts/build-apk.sh    # signierte Release-APK → dist/ und Windows-Downloads
```

UI-Test auf dem Emulator:

```sh
emulator -avd intervall_api36 -no-window -no-audio -no-snapshot -gpu swiftshader_indirect &
adb wait-for-device
./gradlew connectedDebugAndroidTest
```

## Technik

Kotlin 2.5, Jetpack Compose (Material 3), Navigation 3, Room, DataStore, kotlinx.serialization.
Ein Modul mit den Paketen `domain` (reines Kotlin, Timer-Engine), `data`, `service` (Foreground Service, Benachrichtigung, Ton, Shortcuts) und `ui`.

- Spezifikation: [`docs/SPEC.md`](docs/SPEC.md)
- Entscheidungen während der Umsetzung: [`docs/DECISIONS.md`](docs/DECISIONS.md)
- Manuelle Testliste fürs Handy: [`docs/TESTPLAN.md`](docs/TESTPLAN.md)
- Die alte App liegt im Branch `Backup`.
