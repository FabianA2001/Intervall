# Testplan für das POCO X8 Pro

Diese Punkte lassen sich auf dem Emulator nicht sinnvoll prüfen (echte Akku-Optimierung von HyperOS,
Kopfhörer, Musik). Einmal nach der Installation durchgehen.

## Vorbereitung

- [ ] APK installiert, Benachrichtigungen erlaubt, Akku-Optimierung deaktiviert, Autostart erlaubt.
- [ ] Profil „Test“ anlegen: Aufwärmen 0:30, Intervall 0:30, Pause 0:15, Anzahl 4, Sätze 2, Satzpause 0:30, Auslaufen 0:30 (Gesamt 6:00).

## Hintergrund und Display aus

- [ ] „Test“ starten, Display sofort ausschalten, Handy 6 Minuten liegen lassen. Jeder Phasenwechsel ist zu hören, am Ende kommt der Fertig-Ton.
- [ ] Mit einer Stoppuhr prüfen: Der Fertig-Ton kommt nach 6:00 (± 1 s).
- [ ] Ein längeres Workout (≥ 30 min) mit Display aus: Töne kommen weiterhin pünktlich, Timer wurde nicht beendet.

## Ton und Musik

- [ ] Musik in einer anderen App (z. B. Spotify) abspielen, Workout starten: Beim Phasenwechsel wird die Musik kurz leiser und läuft danach normal weiter.
- [ ] Mit Bluetooth-Kopfhörern: Der Ton kommt über die Kopfhörer.
- [ ] Einstellungen → „Ton bei Phasenwechsel“ aus: kein Ton mehr.

## Benachrichtigung und Sperrbildschirm

- [ ] Benachrichtigung zeigt Phase, Runde und laufenden Countdown.
- [ ] Buttons „Pause“/„Weiter“, „Nächste“, „Stopp“ funktionieren – auch auf dem Sperrbildschirm.
- [ ] Antippen der Benachrichtigung öffnet den Timer.
- [ ] Falls HyperOS Live Updates unterstützt: farbiger Phasen-Fortschrittsbalken bzw. Restzeit in der Statusleiste.

## Bild-im-Bild

- [ ] Während eines Workouts nach Hause wischen: Das Timer-Fenster erscheint.
- [ ] Pause und Nächste im PiP-Fenster funktionieren.
- [ ] PiP-Fenster schließen: Workout läuft weiter (Benachrichtigung bleibt).
- [ ] Auf dem Startbildschirm der App (kein Workout) nach Hause wischen: **kein** PiP.

## Bedienung

- [ ] Nächste/Vorherige/+10 s verhalten sich wie erwartet (Vorherige nach > 3 s: Phase neu, sonst eine zurück).
- [ ] Profil speichern, als Favorit markieren, umbenennen, duplizieren, löschen und „Rückgängig“.
- [ ] Langes Drücken auf das App-Icon: „Letztes Workout“ und Favoriten starten direkt.
- [ ] App komplett schließen und neu öffnen: Editorwerte sind noch da.
- [ ] Während eines Workouts die App aus den Recents wischen und neu öffnen: Timer-Bildschirm erscheint direkt.
