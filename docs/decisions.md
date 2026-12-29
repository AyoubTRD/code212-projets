# Décisions de la phase 0

## États d'une soumission

| De | Vers | Quand |
|---|---|---|
| (création) | `VERIFYING` | L'équipe soumet une révision avec son SHA |
| `VERIFYING` | `VERIFIED` | Le build de ce SHA passe |
| `VERIFYING` | `TO_FIX` | Le build de ce SHA échoue |
| `VERIFIED` | `DEPLOYING` | L'encadrant autorise l'image attestée ; le digest approuvé est enregistré |
| `DEPLOYING` | `READY` | Le digest déployé est celui approuvé et `/health` répond |
| `DEPLOYING` | `DEPLOY_FAILED` | Le digest diffère ou le service ne répond pas |

- Toute autre transition est refusée.
- `TO_FIX` et `DEPLOY_FAILED` sont définitifs : l'équipe soumet une nouvelle révision.
- Un résultat de build dont le SHA diffère de celui de la soumission est refusé. Le même résultat reçu deux fois ne change rien.
- Le Product Label n'est pas un état : c'est un attribut, attribué seulement à une soumission `READY` et lié à son commit et à son digest.

## Événements de livraison

Un fichier CSV, une ligne par événement. On ajoute des lignes, on n'en modifie jamais.

```csv
revision,commit,build,digest,event,timestamp
```

| Colonne | Contenu |
|---|---|
| `revision` | Identifiant commun au commit, au build et au déploiement, par exemple `V2` |
| `commit` | SHA complet |
| `build` | Numéro de build Jenkins, vide pour `COMMIT` |
| `digest` | `sha256:…` de l'image, vide tant qu'elle n'est pas publiée |
| `event` | `COMMIT`, `BUILD_PASSED`, `BUILD_FAILED`, `DEPLOYED` ou `DEPLOY_FAILED` |
| `timestamp` | ISO 8601 en UTC, par exemple `2026-12-29T21:30:00Z` |

Le délai commit–recette va de `COMMIT` au premier `DEPLOYED` de la révision. Une révision jamais déployée n'entre pas dans ce délai. Un retour arrière ajoute un `DEPLOYED` pour la révision rétablie.

## Registre d'images

GitHub Container Registry : `ghcr.io/ayoubtrd/code212-projets`.
