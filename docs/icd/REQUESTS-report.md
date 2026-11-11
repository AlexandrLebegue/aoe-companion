# Demandes hors zone — agent `report`

## 1. Champ de réglage « Clé de remontée de bugs »

- Zone demandée : `app/src/main/java/dev/proxboss/aoe/ui/settings/**` et
  éventuellement `app/src/main/java/dev/proxboss/aoe/data/SettingsRepository.kt`.
- Besoin : exposer un champ texte (masqué) dans l'écran Settings, à côté de
  l'URL et du jeton, pour saisir la clé de remontée de bugs.
- API disponible immédiatement :
  `dev.proxboss.aoe.report.ReportConfig.setReportKey(value, context)` persiste
  la clé dans les préférences `aoe_report`. `ReportConfig.reportKey()` la relit.
- Amélioration souhaitée : ajouter la clé dans `SettingsRepository` (clé
  DataStore dédiée) et la pousser vers `ReportConfig` au chargement, pour que
  la clé suive le même cycle de vie que les autres réglages.
- Tant que ce champ n'existe pas, la clé vient de `BuildConfig.REPORT_KEY`
  (vide par défaut = envoi désactivé).

## 2. Instrumentation des erreurs dans les ViewModels

- Zone demandée : `app/src/main/java/dev/proxboss/aoe/ui/**`.
- Besoin : dans chaque branche d'erreur attrapée (`ApiResult.Err`,
  `runCatching(...).onFailure`, exception d'un parseur), appeler :

  ```kotlin
  reportError(throwable, "SessionDetail/chargerSession")
  ```

  avec `import dev.proxboss.aoe.report.reportError`.
- Priorité : `SessionDetailViewModel` (symptôme « clic sur une conversation »),
  puis `SessionsViewModel`, `DiffViewModel`, `CreateSessionViewModel`.
- Le helper est déjà exporté et ne bloque pas l'appelant (écriture disque sur
  `Dispatchers.IO`).

## 3. Note de coordination `net/` (zone `bugfix`)

- `app/src/main/java/dev/proxboss/aoe/net/AoeClient.kt` a reçu deux appels
  `ActionRecorder` (statut HTTP, erreur réseau) pour alimenter `lastActions`.
- Le futur agent `bugfix` doit conserver ces appels en refactorant ce fichier.

## 4. Note de coordination racine

- `AoEApplication` (dans `AppContainer.kt`) a été rendue `open` pour que
  `AoeApp` puisse en hériter et garder les casts `application as AoEApplication`
  existants. Ne pas la refermer.
- `AndroidManifest.xml` pointe désormais vers `.AoeApp`.
