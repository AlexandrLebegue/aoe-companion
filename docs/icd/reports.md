# Remontée automatique des bugs

L'application capture les crashes et les erreurs applicatives, les stocke
localement puis les envoie au homelab. Une session de correction peut ensuite
lire le rapport complet et reproduire le bug sans description manuelle.

Symptôme prioritaire instrumenté : ouverture du détail d'une conversation
(`session/{id}`), qui alimente `screen` et `lastActions`.

## Côté application

Paquet `dev.proxboss.aoe.report` :

- `AoeApp` (racine) installe un `Thread.setDefaultUncaughtExceptionHandler`.
  Le rapport est écrit de façon atomique dans `filesDir/reports/<id>.json`
  avant de déléguer au handler système : l'application plante normalement.
- `ReportQueue` envoie les rapports en coroutine `Dispatchers.IO` vers
  `<serverUrl>/api/bugreports` avec `X-Report-Key`.
- `ActionRecorder` garde les 30 dernières actions (navigation, appels HTTP sans
  query ni corps, erreurs via `reportError`).
- `ReportConfig` lit l'URL du serveur dans les réglages existants et la clé
  dans `BuildConfig.REPORT_KEY` (surchargeable dans les préférences dédiées).
  Clé vide = envoi désactivé (les rapports restent écrits localement).

### Format du rapport

```json
{
  "id": "uuid",
  "createdAt": "2026-11-11T10:00:00Z",
  "kind": "crash | error | manual",
  "message": "java.lang.NullPointerException: …",
  "stacktrace": "texte complet, tronqué à 16 Ko",
  "threadName": "main",
  "screen": "session/abc",
  "appVersion": "0.9.3 (12)",
  "androidVersion": "14 (API 34)",
  "deviceModel": "Google Pixel 8",
  "locale": "fr-FR",
  "lastActions": [
    { "at": "2026-11-11T10:00:00Z", "action": "navigation session/abc" }
  ],
  "serverUrl": "http://homelab:8080",
  "attempts": 0
}
```

Aucun token ni corps de requête n'est inclus. `serverUrl` ne contient jamais
d'identifiant.

## Endpoint de collecte

Serveur : `aoe-store/server` (voir `aoe-store/README.md`).

- `POST /api/bugreports` : corps ≤ 64 Ko, réponse
  `201 {id, fingerprint, duplicate}`.
- `GET /api/bugreports?since=<iso>&limit=50` : métadonnées seules, du plus
  récent au plus ancien.
- `GET /api/bugreports/<id>` : rapport complet.

### Authentification

En-tête `X-Report-Key` comparé en temps constant au contenu de
`data/report.token`. Le fichier est créé au premier démarrage (32 octets
aléatoires, permissions `0600`). Toute autre valeur renvoie `401`.

### Stockage et rétention

- `data/bugreports/<annee>/<mois>/<id>.json`
- `data/bugreports/index.jsonl` : `id`, `createdAt`, `kind`, `message` (200
  caractères max), `fingerprint` = SHA-256 de `kind + message + première frame`.
- Un envoi identique dans les 24 h est marqué `duplicate: true`.

Côté application : suppression après envoi 2xx, 20 tentatives maximum par
rapport, purge des rapports de plus de 7 jours. Les réessais ont lieu au
démarrage, à chaque retour au premier plan et 30 s après un échec.

## Déclencher un correctif

1. Sur le homelab, surveiller `data/bugreports/index.jsonl` ou interroger
   `GET /api/bugreports?since=<dernière date lue>`.
2. Récupérer le rapport complet avec `GET /api/bugreports/<id>`.
3. Lancer la session `bugfix` avec l'`id`, le `stacktrace`, `screen` et
   `lastActions` : la session dispose de quoi reproduire (route, dernier statut
   HTTP, version de l'app).
4. Un `fingerprint` déjà présent avec `duplicate: true` signale une récidive :
   vérifier le correctif précédent au lieu d'ouvrir un nouveau diagnostic.

## Procédure manuelle `curl`

```sh
DATA_DIR=$(mktemp -d)
AOE_STORE_DATA_DIR="$DATA_DIR" PORT=8787 node aoe-store/server/src/index.js &
KEY=$(cat "$DATA_DIR/report.token")

# Envoi d'un rapport (201)
curl -sS -X POST http://127.0.0.1:8787/api/bugreports \
  -H "X-Report-Key: $KEY" \
  -H 'Content-Type: application/json' \
  -d '{
    "id": "11111111-1111-4111-8111-111111111111",
    "createdAt": "2026-11-11T10:00:00Z",
    "kind": "crash",
    "message": "NullPointerException: session",
    "stacktrace": "java.lang.NullPointerException\n\tat dev.proxboss.aoe.ui.detail.SessionDetailViewModel.onStart(SessionDetailViewModel.kt:42)",
    "threadName": "main",
    "screen": "session/abc",
    "appVersion": "0.9.3 (12)",
    "androidVersion": "14 (API 34)",
    "deviceModel": "Google Pixel",
    "locale": "fr-FR",
    "lastActions": [],
    "serverUrl": "http://homelab:8080"
  }'

# Second envoi identique : duplicate = true
# Liste puis détail
curl -sS 'http://127.0.0.1:8787/api/bugreports?limit=10' \
  -H "X-Report-Key: $KEY"
curl -sS http://127.0.0.1:8787/api/bugreports/11111111-1111-4111-8111-111111111111 \
  -H "X-Report-Key: $KEY"

kill %1
```

Pour activer l'envoi depuis un build Android, renseigner
`buildConfigField("String", "REPORT_KEY", "\"<clé>\"")` ou le champ de réglage
demandé dans `REQUESTS-report.md`.
