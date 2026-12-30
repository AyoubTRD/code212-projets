# Chantier 04 — Recette locale par Git

Le fichier livraison/image.txt fixe la référence par digest. Compose applique
la version du commit courant sur 127.0.0.1:8212. La synchronisation est manuelle.
Le contrôle de santé est embarqué dans le Dockerfile.

## Procédure depuis la racine avec Bash

Récupérer promotion.txt et le SHA complet du même build approuvé de main.
Se connecter à GHCR si le paquet est privé. En démonstration locale, suivre
[la publication](provenance.md) puis conserver image.txt et le SHA de chaque
build dans un dossier distinct hors de target. Les digests du registre local
sont propres à cette machine. Depuis un clone neuf, préparer le nouveau digest.

```bash
# Référence et SHA issus du build choisi
bash livraison/recette.sh preparer "$archive/promotion.txt" "$sha"
git add livraison/image.txt
git diff --cached
git commit -m "Promouvoir la révision vérifiée en recette"
# Après revue et intégration, depuis le commit intégré
bash livraison/recette.sh deployer "$archive/promotion.txt" "$sha"
```

Pour restaurer la version précédente, exécuter `git revert <commit-de-promotion>`
sur le commit qui modifie uniquement image.txt. Réappliquer la commande deployer
avec les archives de la version précédente. Le script compare l’identifiant
de l’image en cours à celui de l’image récupérée, attend le statut healthy
puis vérifie HTTP 200 et le corps ok depuis l’hôte.

## Résultats locaux du 30 décembre 2026

| Étape | Commit Git de recette | Digest abrégé | GET /health |
|---|---|---|---|
| Première image | 94bc6fb | 3e0f94e37f35 | 200 ok |
| Deuxième image | e563891 | 8f56d2f8ff5c | 200 ok |
| Retour par git revert | 22e11be | 3e0f94e37f35 | 200 ok |

Le registre localhost:5212 a servi aux deux publications. Même JAR, labels
de révision différents. Les numéros 1 et 2 sont locaux. Aucun déploiement
Argo CD ni build Jenkins ne fait partie de cette expérience.
