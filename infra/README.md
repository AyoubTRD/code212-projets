# Jenkins et SonarQube du projet 2

Conteneurs, volumes et ports distincts de ceux du projet 1, dont les builds restent intacts.

Première installation :

1. `cp .env.example .env`, puis remplir tout sauf `SONAR_TOKEN`
2. `docker compose up -d --build`
3. Quand SonarQube répond, `./setup-sonar.sh`, puis `docker compose up -d jenkins`

Ensuite :

- Jenkins : http://localhost:8091 ; SonarQube : http://localhost:9001
- Arrêter sans perdre les builds : `docker compose stop`
- `index.sh <étiquette>` lance l'indexation manuelle du Multibranch (pas de webhook GitHub)
- `build.sh code212-projets/<branche> <dossier> <étiquette>` lance un build et range ses preuves dans `preuves/<dossier>`
- `approuver.sh code212-projets/main <build> proceedEmpty|abort` répond à une approbation
