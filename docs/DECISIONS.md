# Entscheidungen während der Umsetzung

Kurze Notizen zu Punkten, die das Spec offen ließ oder die angepasst werden mussten.

- **compileSdk 37.2 statt 37**: Die aktuellen Compose-Bibliotheken (BOM 2026.12.00) verlangen mindestens API 37.1. `targetSdk` bleibt 37.
- **Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0**: neueste stabile Versionen am 2026-12-18. AGP 9 bringt Kotlin-Unterstützung eingebaut mit, daher kein `kotlin-android`-Plugin.
- **`.idea/` nicht mehr im Repo**: Es wird ohne Android Studio entwickelt; IDE-Dateien sind ignoriert.
- **Benachrichtigungstext**: Statt „Noch mm:ss gesamt“ (würde ohne sekündliche Updates veralten) zeigt der Text „Als Nächstes: <Phase> <Dauer>“; der Countdown der Phase läuft als Chronometer. Pausiert: „Pausiert · noch mm:ss“.
- **Live Update (Android 16+)**: ProgressStyle mit einem Segment pro Phase, `setRequestPromotedOngoing(true)` und Statusleisten-Text (Restzeit). Ab API 36 wird die Benachrichtigung dafür sekündlich aktualisiert. Hervorgehoben („promoted“) wird sie erst ab Android 16 QPR1; auf dem Emulator-Image (API 36.0) erscheint sie als normale Benachrichtigung mit Balken. Promoted-Benachrichtigungen dürfen nicht colorized sein, daher ab API 36 nur Akzentfarbe statt farbigem Hintergrund.
- **Akku-Hinweis im Timer-Bildschirm**: Der einmalige Hinweis erscheint nach der Benachrichtigungs-Abfrage auf dem Timer-Bildschirm; der Timer läuft dabei bereits.
- **Shortcut bei laufendem Workout**: Ein App-Shortcut ersetzt kein laufendes Workout, sondern öffnet nur den Timer.
