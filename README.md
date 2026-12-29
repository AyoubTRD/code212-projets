# Code 212 Projets

Suivi des versions soumises au Centre Code 212, du commit Git au Product Label.

**État actuel : socle.** Le serveur n'expose que `/health`. Le reste arrive avec les chantiers. La base vient de [reservations-code212](https://github.com/AyoubTRD/reservations-code212) (projet 1, commit `5cd8bdf`).

## Démarrage

Avec un JDK 17+ et Maven 3.9+ :

```sh
mvn -B clean verify
java -jar target/code212-projets-1.0.0.jar 8080
curl -fsS http://127.0.0.1:8080/health
```

Jenkins et SonarQube : voir [infra/README.md](infra/README.md).

## Chantiers

Le détail est dans [Repartition_Projet_02.pdf](Repartition_Projet_02.pdf).

| Chantier | Responsable | Branche |
|---|---|---|
| 01 PostgreSQL | A | `chantier-01-postgresql` |
| 02 Contrat Pact | B | `chantier-02-pact` |
| 03 Provenance de l'image | C | `chantier-03-provenance` |
| 04 GitOps | C | `chantier-04-gitops` |
| 05 Version dégradée | D | `chantier-05-version-degradee` |
| 06 Mesures | D | `chantier-06-mesures` |

Une PR par chantier, relue par une autre personne. Les preuves vont dans `preuves/`, avec le SHA ou le numéro de build. Un contrôle simulé est signalé comme tel.

## À écrire nous-mêmes

Le projet part du projet 1, sans kit de départ. Les éléments que l'énoncé dit fournis sont donc à créer :

| Élément | Responsable |
|---|---|
| Modèle des soumissions, ses tests JUnit et la démonstration V1/V2 | A |
| Dockerfile de l'application | C |
| CSV d'événements fictifs, avec V1 en échec et V2 livrée en 13 minutes | D |

## À finir en phase 0

- [ ] Faire valider le groupe de quatre par l'encadrant
- [ ] Valider à quatre les états et le format des événements
- [ ] Choisir le Jenkins de référence et y obtenir un premier build vert
