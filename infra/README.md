# Jenkins et SonarQube du projet 2

**Jenkins de référence : https://jenkins-code212.ayoubtrd.com** (un compte par membre). Tous les builds et captures du rapport en viennent.

Il tourne sur un serveur, sous un utilisateur dédié `code212` avec Docker sans root, et sort par un tunnel Cloudflare. SonarQube reste local au serveur.

## Installer

1. `cp .env.example .env`, puis remplir tout sauf `SONAR_TOKEN`
2. `docker compose up -d --build`
3. Quand SonarQube répond, `./setup-sonar.sh`, puis `docker compose up -d jenkins`

Jenkins est alors sur http://localhost:8091 et SonarQube sur http://localhost:9001.

Sur le serveur, remplir aussi `JENKINS_PUBLIC_URL`, `TUNNEL_TOKEN`, `DOCKER_SOCK` et `DOCKER_GID` (groupe du socket vu depuis le conteneur : `ls -ln /var/run/docker.sock`), puis `docker compose --profile public up -d`.

## Utiliser

Les scripts visent `JENKINS_PUBLIC_URL` :

- `index.sh <étiquette>` lance l'indexation manuelle du Multibranch, utile si le webhook GitHub, qui la déclenche à chaque push, est absent ou en panne
- `build.sh code212-projets/<branche> <dossier> <étiquette>` lance un build et range ses preuves dans `preuves/<dossier>`
- `approuver.sh code212-projets/main <build> proceedEmpty|abort` répond à une approbation
