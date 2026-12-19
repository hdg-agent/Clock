# Changelog

Toutes les évolutions notables de **Clock (`com.hdg.clock`)** sont documentées dans ce fichier.

## [1.2.0] - 2026-12-19

### Added
- Widget **Alarmes** désormais scrollable via `ListView` + `AlarmsWidgetService` (`RemoteViewsService`) pour parcourir et activer/désactiver toutes les alarmes.
- Bannière d'autorisation plein écran (`ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`) sur Android 14+ dans l'onglet Alarmes.

### Fixed
- Lancement direct et fiable de l'écran de réveil plein écran (`AlarmRingingActivity`) depuis `AlarmService` et `MainActivity`, maintien de l'écran allumé (`FLAG_KEEP_SCREEN_ON`), blocage du retour accidentel et boutons Répéter/Arrêter plus lisibles.

## [1.1.1] - 2026-12-17

### Fixed
- Correction de l'ordre d'injection Hilt dans `AlarmsWidgetProvider.onReceive` et unicité des `PendingIntent` pour rendre le bouton ON/OFF du widget Alarmes immédiatement interactif.

## [1.1.0] - 2026-12-17

### Added
- Nouveau widget **Alarmes** interactif (Material You) affichant en priorité les alarmes actives triées par prochain déclenchement, avec bouton ON/OFF direct et accès rapide `+`.
- Notification publique d'alarme imminente (15 min avant) sur l'écran de verrouillage avec action « Ignorer ».

### Fixed
- Transitions de retour prédictif et fond de fenêtre opaques sur les thèmes Clair, Sombre et AMOLED.
- Planification systématique des alarmes via `AlarmManagerCompat.setAlarmClock` avec `showIntent` dédié et resynchronisation à l'ouverture et aux changements d'autorisation.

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
