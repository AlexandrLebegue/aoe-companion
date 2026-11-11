# AGENT-OWNERSHIP — chantier `feat/aoe-uplift`

Trois lots, deux agents en parallèle sur ce dépôt. Règle absolue : **un agent ne modifie jamais un fichier hors de sa zone**. S'il a besoin d'un changement ailleurs, il l'écrit dans `docs/icd/REQUESTS-<agent>.md` et continue sur sa zone.

## agent `report` — remontée de bugs automatique

Zone propriétaire :
- `app/src/main/java/dev/proxboss/aoe/report/**` (nouveau paquet)
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/dev/proxboss/aoe/AoeApp.kt` (nouveau, classe Application)
- `app/build.gradle.kts` (uniquement pour d'éventuelles dépendances du paquet report)
- `aoe-store/server/**` (endpoint de collecte)
- `docs/icd/reports.md`

Interdits : `app/src/main/java/dev/proxboss/aoe/ui/**`, `app/src/main/res/**`, `aoe-store/cli/**`, `aoe-store/android/**`.

## agent `ui` — refonte visuelle avec le skill unslop

Zone propriétaire :
- `app/src/main/java/dev/proxboss/aoe/ui/**`
- `app/src/main/res/values/**`, `app/src/main/res/values-night/**`
- `app/src/main/res/font/**` (si ajout de police)

Interdits : `app/src/main/AndroidManifest.xml`, `app/src/main/java/dev/proxboss/aoe/report/**`, `aoe-store/**`.

## agent `bugfix` (lancé plus tard, après réception des rapports)

Zone propriétaire : `app/src/main/java/dev/proxboss/aoe/ui/detail/**`, `app/src/main/java/dev/proxboss/aoe/ui/sessions/**`, `app/src/main/java/dev/proxboss/aoe/net/**`, `app/src/main/java/dev/proxboss/aoe/data/**`.

Il démarre seulement quand l'agent `ui` a terminé, pour éviter deux écrivains sur les écrans.

## Discipline commune

- Branche de départ : `feat/aoe-uplift`. Ne jamais commiter sur `main`.
- Commits petits, message en français, un commit par étape terminée.
- Preuve de fin : `./gradlew :app:assembleDebug` doit passer (JDK et SDK déjà installés sur cette machine).
- Pas de `git push`, pas de release : le superviseur relit et pousse.
