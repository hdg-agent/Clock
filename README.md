<div align="center">
  <img alt="Clock Logo" src="graphics/icon.svg" width="120" />
  <h1>Clock</h1>
  <p><strong>com.hdg.clock</strong> — Application Horloge Android simplifiée et modernisée, basée sur Jetpack Compose & Material 3.</p>
</div>

---

## À propos

**Clock** est une réécriture et modernisation complète issue de [FossifyOrg/Clock](https://github.com/FossifyOrg/Clock) (sous licence GPLv3), conçue pour offrir une interface épurée Material You, un socle technique Android moderne et un code allégé sans dépendances héritées.

### Fonctionnalités

- **Horloge & horloges mondiales** : heure locale grand format (avec secondes en option), date, indicateur de prochaine alarme et ajout rapide de villes avec décalage horaire.
- **Alarmes & réveil plein écran** : sélecteur d'heure Material 3, jours de répétition, libellés, sonnerie système, vibreur, répétition (snooze), volume progressif et écran de réveil dédié sur écran verrouillé.
- **Minuteurs multiples** : raccourcis en un clic (`1m`, `3m`, `5m`, `10m`, `15m`, `30m`), pavé numérique rapide, anneau de progression animé, `+1 min`, pause/reprise et notifications interactives.
- **Chronomètre haute précision** : mesure monotone (`SystemClock.elapsedRealtime()`), liste des tours avec mise en avant du meilleur et du moins bon tour, notification interactive.
- **Widgets Material You** : widgets numérique et analogique adaptatifs avec écran de configuration Compose (couleurs dynamiques Android 12+ et opacité du fond).
- **Thèmes & personnalisation** : thème Système, Clair, Sombre et Noir AMOLED, couleurs dynamiques Material You, format 12h/24h et durées configurables.

---

## Stack technique

- **UI** : Kotlin, Jetpack Compose, Material 3 (Dynamic Color, Edge-to-Edge, chiffres tabulaires `tnum`), Navigation Compose, AndroidX SplashScreen
- **Architecture** : MVVM + Unidirectional Data Flow (`StateFlow`), injection de dépendances **Hilt**
- **Persistance** : **Room** (`AlarmEntity`, `TimerEntity`, `WorldClockEntity`) + **DataStore Preferences**
- **Système** : `AlarmManager.setAlarmClock`, Services foreground (`specialUse`), `BroadcastReceiver` (`goAsync()`), `RemoteViews` Material You
- **Qualité & CI** : Tests unitaires JUnit, Detekt (+ règles Compose), Android Lint, GitHub Actions CI

---

## Compilation et vérifications locales

Prérequis : JDK 21 et Android SDK (`compileSdk 37.2`, `targetSdk 36`, `minSdk 26`).

```bash
./gradlew testDebugUnitTest detekt lintDebug assembleDebug assembleRelease
```

---

## Licence

Ce projet est distribué sous licence **GNU General Public License v3.0** — voir [LICENSE](LICENSE).
Basé initialement sur [Fossify Clock](https://github.com/FossifyOrg/Clock) par FossifyOrg.
