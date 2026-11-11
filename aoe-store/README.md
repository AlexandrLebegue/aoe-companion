# aoe-store

Point de collecte du homelab pour les rapports de bug de l'application
AoE Companion.

## Démarrage

Aucune variable d'environnement n'est obligatoire.

```sh
node aoe-store/server/src/index.js
# équivalent : npm start --prefix aoe-store/server
```

Variables optionnelles :

- `AOE_STORE_DATA_DIR` : répertoire des données (défaut
  `aoe-store/server/data`).
- `PORT` ou `AOE_STORE_PORT` : port d'écoute (défaut `8787`).

Au premier démarrage, le serveur crée `data/report.token` (32 octets
aléatoires, permissions `0600`). La clé à configurer côté application est le
contenu de ce fichier.

## Routes

Toutes les routes exigent l'en-tête `X-Report-Key` avec la valeur de
`data/report.token`. Une clé absente ou erronée renvoie `401`.

### `POST /api/bugreports`

Corps JSON : rapport produit par l'application (max 64 Ko). Stocke le rapport
dans `data/bugreports/<annee>/<mois>/<id>.json` et ajoute une ligne à
`data/bugreports/index.jsonl` avec `id`, `createdAt`, `kind`, `message`
(tronqué à 200 caractères) et `fingerprint` (SHA-256 de `kind + message +
première frame de stacktrace`).

Réponse `201` :

```json
{ "id": "…", "fingerprint": "…", "duplicate": false }
```

`duplicate` vaut `true` si la même empreinte a déjà été reçue dans les 24 h.

### `GET /api/bugreports?since=<iso>&limit=50`

Liste les rapports du plus récent au plus ancien, sans le stacktrace complet.
`since` (ISO-8601) et `limit` (1 à 200, défaut 50) sont optionnels.

```json
{ "reports": [ { "id": "…", "createdAt": "…", "kind": "crash",
  "message": "…", "fingerprint": "…", "appVersion": "…" } ],
  "count": 1 }
```

### `GET /api/bugreports/<id>`

Renvoie le rapport complet, stacktrace inclus.

## Exemple `curl`

```sh
DATA_DIR=$(mktemp -d)
AOE_STORE_DATA_DIR="$DATA_DIR" PORT=8787 node aoe-store/server/src/index.js &
KEY=$(cat "$DATA_DIR/report.token")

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

curl -sS 'http://127.0.0.1:8787/api/bugreports?limit=10' \
  -H "X-Report-Key: $KEY"
curl -sS http://127.0.0.1:8787/api/bugreports/11111111-1111-4111-8111-111111111111 \
  -H "X-Report-Key: $KEY"
```

## Stockage

- Un fichier JSON par rapport.
- Index append-only `index.jsonl` pour les listes et la détection de doublons.
- Aucune purge automatique côté serveur : la rétention est laissée à
  l'exploitant du homelab (l'application purge ses rapports locaux après 7
  jours).
