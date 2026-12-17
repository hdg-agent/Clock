# Changelog

Toutes les évolutions notables de **Clock (`com.hdg.clock`)** sont documentées dans ce fichier.

## [1.0.0] - 2026-12-17

### Added
- Nouveau package `com.hdg.clock` et nouvelle identité visuelle avec icône adaptative vectorielle (`foreground`, `background`, `monochrome` Android 13+) et SplashScreen API.
- Nouvelle interface complète en Jetpack Compose & Material 3 (Dynamic Color, thèmes Système / Clair / Sombre / AMOLED, Edge-to-Edge, typographie tabulaire).
- Socle moderne avec Hilt, Room (`AlarmEntity`, `TimerEntity`, `WorldClockEntity`), DataStore Preferences, Navigation Compose et `StateFlow`.
- Écrans modernisés : Horloge & horloges mondiales, Alarmes & réveil plein écran, Minuteurs multiples avec pavé numérique rapide, Chronomètre avec tours, Paramètres.
- Widgets Material You (numérique & analogique) avec écran de configuration Compose.
- Workflow GitHub Actions CI autonome (`testDebugUnitTest`, `detekt`, `lintDebug`, `assembleDebug`).
- Suite de tests unitaires sur le domaine (`AlarmScheduleCalculator`, `TimeFormatters`, `TimerDigitsInput`, `DayOfWeekBit`, `WorldClockCatalog`).

### Removed
- Suppression complète de `fossify-commons`, `EventBus`, `SQLiteOpenHelper`, `AutoFitTextView`, `NumberPicker`, Jetifier, des flavors `foss`/`gplay`, des 19 alias d'icônes et des baselines Detekt/Lint.
