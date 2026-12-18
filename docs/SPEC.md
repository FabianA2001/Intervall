# Intervall – Spezifikation für den kompletten Rewrite

Stand: 2026-12-18 · Status: freigegeben zur autonomen Umsetzung

## 1. Ziel und Kontext

Intervall ist ein privater Intervall-Timer für Training (z. B. Laufen, HIIT, Kraft) auf **einem** Gerät:
**Xiaomi POCO X8 Pro** (HyperOS, Android 16). Die App wird nicht im Play Store veröffentlicht, sondern als
signierte APK manuell installiert.

Der Rewrite ersetzt die bisherige App vollständig. Der alte Stand liegt im Branch `origin/Backup`
(Commit `8d77a65`). Aus dem alten Code wird nur übernommen:

- die Sounddatei `app/src/main/res/raw/notification.wav` (`git show origin/Backup:app/src/main/res/raw/notification.wav`)
- die fachliche Idee (Felder Aufwärmen / Intervall / Pause / Anzahl / Auslaufen, Profile, PiP)

### Probleme der alten App, die der Rewrite beheben muss

| Problem alt | Lösung neu |
|---|---|
| Timer zählt per `delay(1000)` herunter → driftet, stoppt wenn Activity pausiert | Zeitbasis `SystemClock.elapsedRealtime()`, Timer läuft im Foreground Service |
| Bildschirm muss an bleiben, HyperOS beendet die App im Hintergrund | Foreground Service + Partial WakeLock + Benachrichtigung |
| Timer-Zustand hängt an Composable / Activity | Zustand liegt in einer reinen Kotlin-Engine, UI beobachtet nur |
| Profile als `name;a;b;c;d;e`-Textdateien, Name = Dateiname | Room-Datenbank, Validierung, eindeutige IDs |
| Kaum testbar | Domänenlogik als reines Kotlin mit Unit-Tests |

## 2. Umfang

### Im Umfang (v2.0)

1. Workout-Editor mit festen Feldern plus Sätzen und optionalen Phasennamen
2. Profile speichern, bearbeiten, löschen, als Favorit markieren
3. **Schnellstart**: letztes Workout und Favoriten direkt auf dem Startbildschirm, App-Shortcuts am Icon
4. Timer im **Foreground Service** mit Benachrichtigung (inkl. Sperrbildschirm) und Steuer-Buttons
5. **Picture-in-Picture**, automatisch beim Verlassen der App während der Timer läuft
6. **Phasen überspringen**: nächste / vorherige Phase, +10 s
7. **Ton** bei jedem Phasenwechsel (Musik wird kurz leiser)
8. Vollflächig farbiger Timer-Bildschirm
9. Einmaliger Hinweis zur Xiaomi-Akku-Einstellung
10. Signierte Release-APK per Gradle-Task

### Ausdrücklich nicht im Umfang

Sprachansage, Vibration, Countdown-Piepser, Trainingsverlauf/Statistik, Export/Import, Widget,
Wear OS, Cloud-Sync, Mehrsprachigkeit (UI ist nur **Deutsch**), Tablet-Layouts, Querformat-Optimierung
(Querformat darf funktionieren, muss aber nicht gestaltet sein).

## 3. Domänenmodell

Alle Typen in diesem Abschnitt sind reines Kotlin ohne Android-Abhängigkeit (Paket `domain`).

### 3.1 `WorkoutConfig`

| Feld | Typ | Bereich | Default | Bedeutung |
|---|---|---|---|---|
| `warmupSec` | Int | 0 – 5999 | 0 | Aufwärmen, 0 = entfällt |
| `workSec` | Int | 1 – 5999 | 30 | Dauer eines Intervalls |
| `restSec` | Int | 0 – 5999 | 15 | Pause zwischen Intervallen, 0 = keine |
| `rounds` | Int | 1 – 99 | 8 | Intervalle pro Satz |
| `sets` | Int | 1 – 20 | 1 | Anzahl Sätze |
| `setRestSec` | Int | 0 – 5999 | 60 | Pause zwischen Sätzen (nur relevant wenn `sets > 1`) |
| `cooldownSec` | Int | 0 – 5999 | 0 | Auslaufen, 0 = entfällt |
| `workLabel` | String? | max. 20 Zeichen | null | Eigener Name statt „Intervall“ (z. B. „Sprint“) |
| `restLabel` | String? | max. 20 Zeichen | null | Eigener Name statt „Pause“ (z. B. „Gehen“) |

5999 s = 99:59. Werte außerhalb des Bereichs werden beim Erzeugen per `coerceIn` begrenzt.

### 3.2 `PhaseType` und Farben

| Typ | Standard-Label | Farbe (Hintergrund Timer) |
|---|---|---|
| `WARMUP` | Aufwärmen | Amber `#F59E0B` |
| `WORK` | Intervall (oder `workLabel`) | Rot-Orange `#EA580C` |
| `REST` | Pause (oder `restLabel`) | Grün `#16A34A` |
| `SET_REST` | Satzpause | Blau `#2563EB` |
| `COOLDOWN` | Auslaufen | Violett `#7C3AED` |
| (fertig) | Fertig | Neutral dunkel `#1F2937` |

Text auf allen Phasenfarben ist weiß. Kontrast mind. 4.5:1 für die großen Ziffern ist mit diesen Farben gegeben;
falls eine Farbe angepasst wird, muss das weiter gelten.

### 3.3 `Phase` und Expansion

```kotlin
data class Phase(
    val type: PhaseType,
    val durationSec: Int,
    val label: String,
    val round: Int?,   // 1-basiert, nur bei WORK und REST
    val set: Int?,     // 1-basiert, bei WORK, REST, SET_REST
)
fun WorkoutConfig.toPhases(): List<Phase>
fun WorkoutConfig.totalDurationSec(): Int
```

Regeln für `toPhases()` (müssen durch Unit-Tests abgedeckt sein):

1. `WARMUP` zuerst, wenn `warmupSec > 0`.
2. Für jeden Satz `s` in `1..sets`, für jede Runde `r` in `1..rounds`: `WORK` (round=r, set=s).
   Nach jedem `WORK` außer dem letzten des Satzes: `REST`, wenn `restSec > 0`.
3. Zwischen zwei Sätzen (nicht nach dem letzten): `SET_REST`, wenn `setRestSec > 0`.
   Ist `setRestSec == 0` und `restSec > 0`, wird stattdessen ein normales `REST` eingefügt, damit Sätze nie
   ohne Pause aneinanderstoßen, sofern überhaupt Pausen konfiguriert sind.
4. `COOLDOWN` zuletzt, wenn `cooldownSec > 0`.
5. Phasen mit Dauer 0 kommen nie in der Liste vor.

Beispiel: warmup 60, work 30, rest 15, rounds 3, sets 2, setRest 90, cooldown 0 →
`WARMUP 60, WORK 30, REST 15, WORK 30, REST 15, WORK 30, SET_REST 90, WORK 30, REST 15, WORK 30, REST 15, WORK 30`.

### 3.4 `Profile`

```kotlin
data class Profile(
    val id: Long,
    val name: String,          // 1–40 Zeichen, getrimmt, eindeutig (case-insensitive)
    val config: WorkoutConfig,
    val isFavorite: Boolean,
    val createdAt: Instant,
    val lastUsedAt: Instant?,
)
```

## 4. Timer-Engine

Reine Kotlin-Klasse `TimerEngine` (Paket `domain`), testbar mit einer injizierten Uhr
(`interface Clock { fun elapsedMillis(): Long }`, in Produktion `SystemClock.elapsedRealtime()`).

### 4.1 Zustand

```kotlin
sealed interface TimerState {
    data object Idle : TimerState
    data class Active(
        val phases: List<Phase>,
        val index: Int,
        val phaseEndsAtMillis: Long?,   // gesetzt wenn laufend
        val remainingMillis: Long,      // maßgeblich wenn pausiert
        val isRunning: Boolean,
        val sourceName: String?,        // Profilname oder null bei Ad-hoc-Workout
    ) : TimerState
    data class Finished(val sourceName: String?, val totalSec: Int) : TimerState
}
```

Abgeleitete Werte (als Funktionen/Properties, für UI und Benachrichtigung):
verbleibende Sekunden der Phase (**aufgerundet**, `ceil(remainingMillis / 1000)`), Fortschritt der Phase 0..1,
verbleibende Gesamtzeit, aktuelle Phase, nächste Phase, „Runde r/rounds“, „Satz s/sets“ (nur wenn `sets > 1`).

### 4.2 Aktionen

| Aktion | Verhalten |
|---|---|
| `start(config, sourceName)` | Phasen erzeugen, Index 0, läuft sofort. Leere Phasenliste ist unmöglich, da `workSec ≥ 1` und `rounds ≥ 1`. |
| `pause()` | `remainingMillis` einfrieren, `isRunning = false` |
| `resume()` | `phaseEndsAtMillis = now + remainingMillis` |
| `toggle()` | pause/resume |
| `next()` | Zur nächsten Phase springen (volle Dauer). Auf letzter Phase → `Finished`. Kein Ton. |
| `previous()` | Sind in der aktuellen Phase > 3 s vergangen: aktuelle Phase neu starten; sonst vorherige Phase mit voller Dauer (auf Index 0: Phase 0 neu starten). Kein Ton. |
| `addTime(10_000)` | Verlängert die aktuelle Phase um 10 s (laufend und pausiert). |
| `stop()` | → `Idle` |
| `tick(now)` | Wird vom Service aufgerufen. Ist `now ≥ phaseEndsAtMillis`: zur nächsten Phase wechseln, wobei der Überhang abgezogen wird (neues Ende = altes Ende + Dauer der neuen Phase, nicht `now + Dauer`), mehrere Phasen am Stück überspringen falls nötig. Gibt ein Ereignis `PhaseChanged` bzw. `Finished` zurück, auf das der Service mit Ton reagiert. |

Der Zustand wird als `StateFlow<TimerState>` angeboten.

## 5. Hintergrundbetrieb: `TimerService`

- `TimerService` ist ein **Foreground Service** mit `foregroundServiceType="specialUse"` und
  `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="Intervall-Trainings-Timer"/>`.
  (Begründung: `health` verlangt Sensor-/Aktivitäts-Berechtigungen, die die App nicht braucht; für Sideloading ist `specialUse` unproblematisch.)
- Der Service besitzt die einzige `TimerEngine`-Instanz. UI bindet sich über ein prozessweites
  Singleton (`TimerRepository` im `AppContainer`), das Engine-Flow und Kommandos bereitstellt.
  Kommandos von außen (Benachrichtigung, PiP, Shortcuts) kommen als Intents mit Actions
  `START`, `TOGGLE`, `NEXT`, `PREVIOUS`, `ADD_10`, `STOP`.
- Tick-Schleife: Coroutine im Service, die bis zum nächsten relevanten Zeitpunkt schläft
  (nächster Sekundenwechsel bzw. Phasenende), dann `tick()` aufruft. Keine fortlaufende Zählung.
- **Partial WakeLock**, solange der Timer läuft (mit Timeout = verbleibende Gesamtzeit + 60 s),
  freigeben bei Pause, Stop, Fertig. So erfolgen Phasenwechsel und Ton auch bei ausgeschaltetem Display pünktlich.
- Bei `Finished`: Ton abspielen, Benachrichtigung zeigt „Fertig – <Name>, <Gesamtdauer>“ für 5 s
  bzw. bis zum Antippen, danach `stopForeground` und `stopSelf`.
- Bei `Idle` (Stop): Service beendet sich sofort.
- `onStartCommand` ohne Intent (Neustart durch System) → Service beendet sich sauber (`START_NOT_STICKY`).

### 5.1 Benachrichtigung

- Kanal „Laufender Timer“, Wichtigkeit LOW (kein eigener Benachrichtigungston), Sichtbarkeit PUBLIC (Sperrbildschirm).
- Inhalt: Titel = Phasenlabel + „· Runde r/n“; Text = „Noch mm:ss gesamt“ bzw. „Pausiert“.
- Countdown über `setUsesChronometer(true)` + `setChronometerCountDown(true)` + `setWhen(phaseEndWallClock)`,
  damit die Benachrichtigung nicht jede Sekunde aktualisiert werden muss. Aktualisierung nur bei
  Phasenwechsel, Pause/Weiter, Sprung, +10 s.
- Farbe (`setColor` + `setColorized(true)`) = Phasenfarbe.
- Aktionen: „Pause“/„Weiter“, „Nächste“, „Stopp“.
- Antippen öffnet den Timer-Bildschirm.
- Auf API ≥ 36: zusätzlich `Notification.ProgressStyle` mit einem Segment pro Phase in Phasenfarbe
  und Fortschritt = vergangene Gesamtzeit, als **Live Update** (promoted ongoing), falls das System es erlaubt.
  Fehlt die Unterstützung, wird ohne ProgressStyle weitergemacht (kein Absturz).
- `POST_NOTIFICATIONS` wird beim ersten Timer-Start angefragt. Wird sie verweigert, läuft der Timer trotzdem
  (Service ohne sichtbare Benachrichtigung ist auf Android 13+ zulässig), auf dem Startbildschirm erscheint
  ein dezenter Hinweis mit Button zu den App-Einstellungen.

### 5.2 Ton

- Datei `res/raw/notification.wav` aus dem Backup-Branch.
- Abspielen über `SoundPool` (geringe Latenz), `AudioAttributes` mit `USAGE_MEDIA` + `CONTENT_TYPE_SONIFICATION`,
  sodass die Lautstärke der Medienlautstärke folgt und über Kopfhörer kommt.
- Vor dem Abspielen `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` anfordern, nach Ende (Dauer der Datei + 100 ms) wieder abgeben → laufende Musik wird kurz leiser, nicht pausiert.
- Ton bei: jedem automatischen Phasenwechsel und bei `Finished`. Kein Ton bei manuellem Sprung, Start, Pause.
- Einstellung „Ton“ an/aus (Default an).

## 6. Picture-in-Picture

- Activity mit `supportsPictureInPicture="true"`, `resizeableActivity="true"`.
- Solange ein Timer aktiv ist und der Timer-Bildschirm sichtbar ist: `setAutoEnterEnabled(true)` und
  `setSeamlessResizeEnabled(true)` → beim Home-Swipe geht die App automatisch in PiP. Sonst `setAutoEnterEnabled(false)`.
- Seitenverhältnis 4:3 (wie bisher). `setSourceRectHint` auf die Timer-Fläche.
- PiP-Inhalt: vollflächig Phasenfarbe, große Restzeit, darunter Phasenlabel. Keine Buttons im Compose-Inhalt.
- PiP-Aktionen (`RemoteAction`): Pause/Weiter, Nächste. Aktualisierung der Params bei Zustandswechsel.
- Erkennung des PiP-Zustands in Compose über `rememberIsInPipMode()`-Hilfsfunktion
  (basierend auf `OnPictureInPictureModeChangedProvider` von `androidx.activity`), nicht über Callbacks in der Activity.
- Wenn der Timer im PiP endet, zeigt PiP „Fertig“; Schließen des PiP-Fensters stoppt den Timer **nicht**
  (Service läuft weiter, Benachrichtigung bleibt).

## 7. Bildschirme und UX

Material 3, **dunkles Theme** als Standard (System-Theme folgen ist erlaubt), Edge-to-Edge.
Kein Dynamic Color – die Phasenfarben sollen konstant sein. Navigation mit **Navigation 3** (`androidx.navigation3`), drei Ziele plus Einstellungen.

### 7.1 Start (Editor + Schnellstart)

Von oben nach unten:

1. **Schnellstart-Bereich** (nur sichtbar, wenn Daten vorhanden):
   - Karte „Zuletzt“: Name (oder „Eigenes Workout“), Kurzbeschreibung (z. B. „8 × 0:30 / 0:15 · 12:45 gesamt“), großer Play-Button → startet sofort.
   - Darunter horizontal scrollbare Chips der Favoriten (Play-Icon + Name) → startet sofort.
2. **Editor**: eine Karte pro Feld (Aufwärmen, Intervall, Pause, Anzahl, Sätze, Satzpause, Auslaufen).
   - Jede Zeitzeile: Label links, rechts `−` Button, Wert `mm:ss`, `+` Button. Schrittweite: 5 s (Wert < 1 min), 15 s (< 5 min), 30 s darüber. Langes Drücken wiederholt.
   - Antippen des Werts öffnet einen Dialog mit Zifferneingabe (Minuten, Sekunden; Sekunden max. 59).
   - Zählerzeilen (Anzahl, Sätze) mit `−`/`+`, Schritt 1.
   - „Satzpause“ ist nur sichtbar, wenn Sätze > 1.
   - Aufklappbarer Bereich „Namen“ mit zwei Textfeldern für `workLabel` und `restLabel`.
3. **Zusammenfassung**: „Gesamt mm:ss · n Phasen“.
4. Fixierte untere Leiste: großer Button **„Start“**, daneben Icon-Buttons „Speichern“ (Dialog mit Name; bei geladenem Profil Optionen „Profil aktualisieren“ / „Als neues Profil“) und „Profile“.

Wird ein Profil geladen, steht dessen Name als Titel über dem Editor mit „×“ zum Zurücksetzen auf ein ungespeichertes Workout.
Der Editorzustand wird bei jeder Änderung in DataStore gespeichert und beim App-Start wiederhergestellt.

### 7.2 Profile

- Liste, sortiert: Favoriten zuerst, dann nach `lastUsedAt` absteigend, dann Name.
- Eintrag: Name, Kurzbeschreibung, Gesamtdauer, Stern (Favorit umschalten), Play-Button (startet sofort).
- Antippen des Eintrags lädt das Profil in den Editor und navigiert zurück zum Start.
- Wischen nach links löscht, mit Snackbar „Profil gelöscht · Rückgängig“ (kein Bestätigungsdialog).
- Überlaufmenü: Umbenennen, Duplizieren.
- Leerer Zustand: „Noch keine Profile. Stell ein Workout zusammen und tippe auf Speichern.“

### 7.3 Timer

Vollflächig in der Farbe der aktuellen Phase; Farbwechsel animiert (300 ms).

- Oben: Phasenlabel groß (z. B. „SPRINT“), darunter „Runde 3/8“ und ggf. „Satz 1/2“; oben rechts Profilname klein.
- Mitte: Fortschrittsring der aktuellen Phase, darin die Restzeit in sehr großer Schrift
  (mind. 96 sp, tabellarische Ziffern, `mm:ss`, ab 1 h `h:mm:ss`).
- Unter dem Ring: „Als Nächstes: Pause 0:15“ bzw. „Als Nächstes: Fertig“, und „Gesamt noch 9:30“.
- Unten Steuerleiste: `⏮` (previous), großer `⏯` (toggle), `⏭` (next), `+10 s`.
- „Beenden“: Button oben links (×); öffnet Bestätigungsdialog „Workout beenden?“. Zurück-Geste öffnet denselben Dialog.
- Während der Timer läuft und der Bildschirm sichtbar ist: Display bleibt an (`FLAG_KEEP_SCREEN_ON` nur auf diesem Bildschirm, nicht global).
- Fertig-Zustand: Neutrale Farbe, „Fertig!“, Gesamtdauer, Buttons „Nochmal“ und „Schließen“.
- Wird die App geöffnet, während ein Timer aktiv ist, startet sie direkt auf diesem Bildschirm.

### 7.4 Einstellungen (klein, über Zahnrad auf dem Start-Bildschirm)

- Ton an/aus
- „Akku-Optimierung für Intervall deaktivieren“ (siehe 7.5)
- Version

### 7.5 Xiaomi-/HyperOS-Hinweis

Beim ersten Timer-Start einmalig ein Dialog „Damit der Timer zuverlässig im Hintergrund läuft …“ mit
Button „Einstellungen öffnen“, der `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` für die App auslöst
(Berechtigung `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, für Sideloading zulässig), und dem Text, zusätzlich in den
App-Infos „Autostart“ zu erlauben und unter „Energiesparmodus“ „Keine Einschränkungen“ zu wählen.
Ist die App bereits ausgenommen (`PowerManager.isIgnoringBatteryOptimizations`), entfällt der Dialog.

### 7.6 App-Shortcuts

Dynamische Shortcuts über `ShortcutManagerCompat` (max. 4): „Letztes Workout“ + bis zu 3 Favoriten.
Shortcut-Intent öffnet `MainActivity` mit Extra `profileId` bzw. `last=true` und startet den Timer sofort.
Shortcuts werden bei jeder Änderung an Favoriten / letztem Workout aktualisiert.

## 8. Persistenz

- **Room** für Profile (Tabelle `profiles`, `WorkoutConfig` als eingebettete Spalten). Schema-Export ins Repo (`app/schemas`).
- **DataStore (Preferences)** für: aktueller Editorzustand, letztes gestartetes Workout (Config + optional Profil-ID + Name), Einstellungen, „Akku-Hinweis gezeigt“.
- Kein Import der alten `.profile`-Dateien (die neue APK hat eine andere Signatur, die alte App muss ohnehin deinstalliert werden; es gibt nur wenige Profile).
- `android:allowBackup="false"` (private App, keine Cloud-Sicherung nötig).

## 9. Architektur und Technik

- Ein Gradle-Modul `:app`, Pakete:
  - `domain` – `WorkoutConfig`, `Phase`, `TimerEngine`, Formatierung. **Keine Android-Imports.**
  - `data` – Room, DataStore, `ProfileRepository`, `SettingsRepository`, `TimerRepository`.
  - `service` – `TimerService`, Benachrichtigung, `SoundPlayer`, WakeLock.
  - `ui` – Theme, Bildschirme, ViewModels, PiP-Helfer.
  - `AppContainer` – manuelle Dependency Injection (kein Hilt/Koin), erzeugt in `IntervallApp : Application`.
- ViewModels mit `StateFlow` UI-State, Compose sammelt mit `collectAsStateWithLifecycle`.
- Versionen: jeweils **neueste stabile** Version zum Umsetzungszeitpunkt, verwaltet in `gradle/libs.versions.toml`.
  Orientierung: AGP 9.x, Kotlin 2.3.x, Compose BOM aktuell, Navigation 3, Room 2.8+ mit KSP, DataStore 1.1+.
- `compileSdk = 37`, `targetSdk = 37`, `minSdk = 31`. Java/Kotlin-Toolchain 21.
- `applicationId = "de.fabian.intervall"` (neu, damit die alte App parallel existieren kann, bis sie deinstalliert wird). App-Name „Intervall“. `versionName = "2.0.0"`.
- Neues, schlichtes adaptives App-Icon (Vektor, Stoppuhr/Intervall-Balken in Orange auf Dunkel), inkl. Monochrome-Layer.
- Kein Netzwerkzugriff, keine Analytics, keine Drittanbieter-Bibliotheken außer AndroidX/Kotlin.

## 10. Build, Signierung, Auslieferung

- Release-Keystore: `~/.android/intervall-release.jks`, wird bei Bedarf durch `scripts/create-keystore.sh` erzeugt
  (`keytool`, RSA 4096, 10000 Tage). Zugangsdaten in `~/.gradle/gradle.properties`
  (`INTERVALL_STORE_FILE`, `INTERVALL_STORE_PASSWORD`, `INTERVALL_KEY_ALIAS`, `INTERVALL_KEY_PASSWORD`).
  **Keystore und Passwörter nie ins Repo.** Fehlen die Properties, wird der Release mit dem Debug-Key signiert und eine Warnung ausgegeben.
- Release-Build mit R8 (`isMinifyEnabled = true`, `isShrinkResources = true`).
- Skript `scripts/build-apk.sh`:
  1. `./gradlew clean lint testDebugUnitTest assembleRelease`
  2. kopiert die APK nach `dist/Intervall-<versionName>.apk` (Ordner `dist/` ist in `.gitignore`)
  3. kopiert sie zusätzlich nach `/mnt/c/Users/fabia/Downloads/`, falls dieser Ordner existiert
- `README.md` neu schreiben: Funktionen, Screenshots (Platzhalter bis vorhanden), Build-Anleitung, Installation auf dem Handy
  (APK öffnen, „Unbekannte Apps installieren“ erlauben, alte App `com.intervall` deinstallieren, Xiaomi-Einstellungen aus 7.5).

## 11. Tests und Qualität

- **Unit-Tests (JVM)**, Pflicht:
  - `toPhases()`: alle Regeln aus 3.3, inkl. Beispiel, `sets = 1`, `restSec = 0`, `setRestSec = 0`, Grenzwerte.
  - `totalDurationSec()`.
  - `TimerEngine` mit Fake-Clock: Start, Pause/Weiter ohne Drift, `tick` mit Überhang und übersprungenen Phasen,
    `next` auf letzter Phase → Finished, `previous` mit 3-s-Regel, `addTime` laufend/pausiert, Ereignisse für Ton.
  - Zeitformatierung (`0:05`, `1:00`, `59:59`, `1:00:00`, Aufrundung).
  - Profilnamen-Validierung.
- **Room-Test** (instrumentiert oder Robolectric): Speichern, Laden, Eindeutigkeit, Sortierung.
- **Compose-UI-Smoke-Test** (instrumentiert, Emulator): Editor → Start → Timer-Bildschirm zeigt erwartete Zeit → Pause → Beenden.
- `./gradlew lint` ohne Fehler; Warnungen zu Abhängigkeitsversionen dürfen bleiben.
- Manuelle Prüfung auf dem POCO durch den Nutzer (Checkliste in `docs/TESTPLAN.md`, vom Agenten erstellt):
  Display aus während Workout, Musik + Ton (Ducking), PiP per Home-Geste, Benachrichtigungsbuttons, Sperrbildschirm, Shortcuts.

## 12. Entwicklungsumgebung (bereits eingerichtet)

- Fedora 42 unter WSL2, JDK 21 (`/usr/lib/jvm/java-21-openjdk`), Android SDK in `~/Android/Sdk`
  (platform-tools, platforms 36 + 37.0, build-tools 36.0.0 + 37.0.0, emulator).
- Umgebungsvariablen `JAVA_HOME`, `ANDROID_HOME`, `PATH` stehen in `~/.zshrc`. Nicht-interaktive Shells laden sie ggf. nicht → in Skripten explizit setzen oder `local.properties` mit `sdk.dir` anlegen (nicht committen).
- Emulator: AVD `intervall_api36` (Android 16, x86_64, KVM). Headless starten:
  `emulator -avd intervall_api36 -no-window -no-audio -no-snapshot -gpu swiftshader_indirect &`
- Kein Android Studio; alles über Gradle Wrapper und CLI.

## 13. Meilensteine für die autonome Umsetzung

Jeder Meilenstein endet mit grünem `./gradlew lint testDebugUnitTest assembleDebug` und **einem Commit** auf `master`
(Conventional Commits, deutsch oder englisch, konsistent). Kein Push ohne Rückfrage.

1. **Neues Grundgerüst**: alten Code entfernen (Sound behalten), neues Projekt mit Version-Catalog, Theme, leerem Navigation-3-Gerüst, `AppContainer`, `.gitignore`, `CLAUDE.md` aktualisieren. Build läuft.
2. **Domäne**: `WorkoutConfig`, `Phase`, `toPhases`, Formatierung, `TimerEngine` + vollständige Unit-Tests.
3. **Persistenz**: Room, DataStore, Repositories, Tests.
4. **Editor + Profile-UI**: Start- und Profil-Bildschirm vollständig nach 7.1/7.2.
5. **Service + Benachrichtigung + Ton**: `TimerService`, WakeLock, Benachrichtigung inkl. Aktionen, SoundPool mit Ducking.
6. **Timer-Bildschirm**: nach 7.3, inkl. Fertig-Zustand, Keep-Screen-On, Wiedereinstieg.
7. **PiP**: nach Abschnitt 6.
8. **Schnellstart + Shortcuts + Einstellungen + Akku-Hinweis**: 7.1 (Schnellstart), 7.4–7.6.
9. **Live Update / ProgressStyle** (API 36+) nach 5.1.
10. **Release**: Icon, Keystore-Skript, `build-apk.sh`, R8-Regeln, README, `docs/TESTPLAN.md`, UI-Smoke-Test auf Emulator, finale APK in `dist/` und Windows-Downloads.

Bei Unklarheiten entscheidet der Agent im Sinne dieses Specs (einfach, zuverlässig, gut ablesbar beim Training)
und dokumentiert die Entscheidung kurz in `docs/DECISIONS.md`.

## 14. Abnahmekriterien

- [ ] Workout mit Aufwärmen, 2 Sätzen à 8 Runden und Auslaufen läuft bei ausgeschaltetem Display komplett durch, Töne kommen pünktlich (Abweichung < 0,5 s gegenüber Soll über 30 min).
- [ ] Musik einer anderen App wird beim Ton kurz leiser und läuft weiter.
- [ ] Benachrichtigung auf Sperrbildschirm zeigt Phase, Countdown, Buttons funktionieren.
- [ ] Home-Geste während laufendem Timer → PiP; Pause/Nächste im PiP funktionieren.
- [ ] Nächste / Vorherige / +10 s verhalten sich nach 4.2.
- [ ] Profil speichern, laden, favorisieren, löschen mit Rückgängig.
- [ ] Letztes Workout und Favoriten per Schnellstart und per App-Shortcut startbar.
- [ ] App nach Beenden und Neustart: Editorzustand wiederhergestellt; bei aktivem Timer direkt Timer-Bildschirm.
- [ ] Alle Unit-Tests grün, Lint ohne Fehler, signierte Release-APK in `dist/`.
