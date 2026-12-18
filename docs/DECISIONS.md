# Entscheidungen während der Umsetzung

Kurze Notizen zu Punkten, die das Spec offen ließ oder die angepasst werden mussten.

- **compileSdk 37.2 statt 37**: Die aktuellen Compose-Bibliotheken (BOM 2026.12.00) verlangen mindestens API 37.1. `targetSdk` bleibt 37.
- **Gradle 9.9.4, AGP 9.5.3, Kotlin 2.5.0**: neueste stabile Versionen am 2026-12-18. AGP 9 bringt Kotlin-Unterstützung eingebaut mit, daher kein `kotlin-android`-Plugin.
- **`.idea/` nicht mehr im Repo**: Es wird ohne Android Studio entwickelt; IDE-Dateien sind ignoriert.
