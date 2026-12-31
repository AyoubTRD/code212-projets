# Chantier 03 — Provenance

Sur main, après les contrôles Maven et Sonar, Jenkins utilise le JAR déjà vérifié.
Configurer dans Jenkins un identifiant utilisateur et mot de passe nommé
`ghcr-code212` avec un compte autorisé à publier dans le paquet et son jeton GHCR.
Réserver cet accès aux builds de confiance. Le registre par défaut est
`ghcr.io/ayoubtrd/code212-projets`. Le tag combine le SHA et le numéro du build.

Le SBOM CycloneDX couvre le projet Maven et ses dépendances applicatives,
hors système et JRE de l’image. Le socle sans dépendance de production peut
donc avoir une liste vide. Le manifeste provenance.json est non signé.
Il associe commit, build, digest de registre et sommes SHA-256 du JAR et du SBOM.
La confiance repose sur les archives du build Jenkins. Le label OCI est contrôlé au pull.

## Reproduction locale depuis Git Bash

Démarrer Docker et utiliser un port libre. Créer le registre une seule fois.

```bash
docker run -d --name code212-registre-c -p 127.0.0.1:5212:5000 registry:2
export REGISTRE=localhost:5212/code212
export COMMIT_CONSTRUIT=$(git rev-parse HEAD) BUILD_NUMBER=1
mvn -B clean verify org.cyclonedx:cyclonedx-maven-plugin:2.9.1:makeBom
sha256sum target/code212-projets-1.0.0.jar > code212-projets.sha256
bash livraison/publier.sh && bash livraison/tester.sh
```

Conserver target/bom.json, provenance.json, image.txt, push.log, refus.log et accord.log
avant le prochain clean. Le test négatif propose le digest de la base Temurin.
Le contrôle exige le code de refus 3. Le test positif récupère l’image publiée
et attend une réponse HTTP 200 avec le corps ok. Après approbation, Jenkins
revérifie la référence sans reconstruction et archive promotion.txt.
En local les numéros sont choisis pour la démonstration et ne désignent aucun build Jenkins.
