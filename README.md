# Code 212 Projets

Suivi des versions soumises au Centre Code 212, du commit Git au Product Label.

Le serveur expose `/health`. Le journal des soumissions s'utilise en ligne de commande. La base vient de [reservations-code212](https://github.com/AyoubTRD/reservations-code212) (projet 1, commit `5cd8bdf`).

## Démarrage

Avec un JDK 17+ et Maven 3.9+ :

```sh
mvn -B clean verify
java -jar target/code212-projets-1.0.0.jar 8080
curl -fsS http://127.0.0.1:8080/health
```

Jenkins de référence : https://jenkins-code212.ayoubtrd.com. Installation et scripts : voir [infra/README.md](infra/README.md).

## Journal des soumissions

Il garde l'état de chaque version dans PostgreSQL et ajoute chaque événement à un CSV, au format de [docs/decisions.md](docs/decisions.md). Il faut Docker et le JAR construit.

```sh
bash suivi/journal.sh          # liste des commandes
bash suivi/journal.sh show     # état de chaque version
bash suivi/demo.sh             # déroule V1, V2 et V3
```

La démonstration utilise de vrais commits, builds Jenkins et images de GHCR. Trois points sont simplifiés : un script transmet les résultats de Jenkins au journal, les commandes ne demandent pas d'identification, et l'échec de V3 est provoqué en lançant une autre image que celle approuvée. Si les images sont privées, se connecter d'abord avec `docker login ghcr.io`. Le résultat d'une exécution est dans [preuves/scenario-v1-v2-v3](preuves/scenario-v1-v2-v3).

## Chantiers

États, événements et registre : voir [docs/decisions.md](docs/decisions.md).

Le détail est dans [Repartition_Projet_02.pdf](Repartition_Projet_02.pdf).

| | Membre | Rôle |
|---|---|---|
| A | Ayoub ([@AyoubTRD](https://github.com/AyoubTRD)) | Java et données |
| B | Anass ([@anasschadli](https://github.com/anasschadli)) | CI et contrat |
| C | Ilyass ([@ilyass-t](https://github.com/ilyass-t)) | Image et déploiement |
| D | Radouane ([@OukikRadouane](https://github.com/OukikRadouane)) | Mesures et rapport |

| Chantier | Responsable | Branche |
|---|---|---|
| 01 PostgreSQL | Ayoub | `chantier-01-postgresql` |
| 02 Contrat Pact | Anass | `chantier-02-pact` |
| 03 Provenance de l'image | Ilyass | `chantier-03-provenance` |
| 04 GitOps | Ilyass | `chantier-04-gitops` |
| 05 Version dégradée | Radouane | `chantier-05-version-degradee` |
| 06 Mesures | Radouane | `chantier-06-mesures` |

Une PR par chantier, relue par une autre personne. Les preuves vont dans `preuves/`, avec le SHA ou le numéro de build. Un contrôle simulé est signalé comme tel.

## À écrire nous-mêmes

Le projet part du projet 1, sans kit de départ. Les éléments que l'énoncé dit fournis sont donc à créer :

| Élément | Responsable |
|---|---|
| Modèle des soumissions, ses tests JUnit et la démonstration V1/V2 | Ayoub |
| Dockerfile de l'application | Ilyass |
| CSV d'événements fictifs, avec V1 en échec et V2 livrée en 13 minutes | Radouane |

[Chantier 03 — Publication et preuves](docs/provenance.md)
[Chantier 04 — Recette et retour arrière](docs/recette.md)
