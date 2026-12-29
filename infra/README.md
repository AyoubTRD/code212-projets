# Environnement Jenkins et SonarQube du TP

- Démarrer : `docker compose up -d` ; arrêter sans perdre les builds : `docker compose stop`
- Jenkins : http://localhost:8090 ; SonarQube : http://localhost:9000 (identifiants dans `.env`, à ne pas partager)
- `build.sh <job> <dossier> <étiquette>` lance un build et range ses preuves
- `index.sh <étiquette>` lance l'indexation manuelle du Multibranch
- `approuver.sh <job> <build> proceedEmpty|abort` répond à une approbation
- Première installation : `setup-sonar.sh` après le démarrage de SonarQube, puis `docker compose up -d jenkins`
