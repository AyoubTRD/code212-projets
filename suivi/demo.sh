#!/usr/bin/env bash
# Déroule V1, V2 et V3 avec de vrais commits, builds Jenkins et images de GHCR.
# Repart d'un journal vide, dans une base et un CSV réservés à la démonstration.
# L'échec de V3 est provoqué : on lance volontairement une autre image que celle approuvée.
set -euo pipefail
cd "$(dirname "$0")/.."
export COMPOSE_PROJECT_NAME=code212-suivi-demo LOGBOOK_CSV=target/suivi-demo/evenements.csv
export LOGBOOK_DB_PORT=5434 LOGBOOK_DB_URL='jdbc:postgresql://127.0.0.1:5434/code212?user=code212'
projet=code212-projets
depot=ghcr.io/ayoubtrd/code212-projets
port=8213

# Branche chantier-01-postgresql, build 4 : migration défectueuse
v1_commit=28d17ee1784ee891aad15ddbe718c304ad8c2473
# main, builds 8 et 9
v2_commit=d7f06922528e321f2d5c8af39b823558056c4faa
v2_digest=sha256:1ea4010251883555f73ef791da38a657a12faeaa531881e55b34e7a0af5f8ba0
v3_commit=a2c5e43745e80d0da68f07def9a14f21b003bf71
v3_digest=sha256:b5695824e6c2437851c3484a11960fb7f82b31f45a73d3f99314f6c43fd93ef0

conteneur=
nettoyer() {
    [[ -z $conteneur ]] || docker rm -f "$conteneur" >/dev/null
    docker compose -f suivi/compose.yaml down -v >/dev/null 2>&1
}
trap nettoyer EXIT
journal() { echo "\$ journal.sh $*"; bash suivi/journal.sh "$@"; }
heure() { git show -s --format=%cI "$1"; }

# Lance une image par digest, puis note le digest du conteneur et la réponse de /health.
recette() {
    local revision=$1 digest=$2 sante=ko lance
    [[ -z $conteneur ]] || docker rm -f "$conteneur" >/dev/null
    conteneur=$(docker run -d -p "127.0.0.1:$port:8080" "$depot@$digest")
    for _ in {1..30}; do
        [[ $(curl -s --max-time 2 "http://127.0.0.1:$port/health" || true) == ok ]] && { sante=ok; break; }
        sleep 1
    done
    lance=$(docker inspect -f '{{.Config.Image}}' "$conteneur")
    echo "Recette : image lancée ${lance#*@}, /health $sante"
    journal deployed "$projet" "$revision" "${lance#*@}" "$sante"
}

docker compose -f suivi/compose.yaml down -v >/dev/null 2>&1
rm -f "$LOGBOOK_CSV"

echo "== V1 : les tests échouent"
journal submit "$projet" V1 "$v1_commit" "$(heure "$v1_commit")"
journal build "$projet" V1 "$v1_commit" 4 failed 2026-12-31T14:38:27Z

echo; echo "== V2 : livrée"
journal submit "$projet" V2 "$v2_commit" "$(heure "$v2_commit")"
echo "Contrôle : le résultat d'un autre commit est refusé"
if journal build "$projet" V2 "$v1_commit" 4 passed; then echo "ERREUR : accepté"; exit 1; fi
journal build "$projet" V2 "$v2_commit" 8 passed 2026-12-31T14:53:10Z
journal approve "$projet" V2 "$v2_digest"
echo "Contrôle : pas de label avant READY"
if journal label "$projet" V2; then echo "ERREUR : accepté"; exit 1; fi
recette V2 "$v2_digest"
journal label "$projet" V2

echo; echo "== V3 : le déploiement échoue (échec provoqué)"
journal submit "$projet" V3 "$v3_commit" "$(heure "$v3_commit")"
journal build "$projet" V3 "$v3_commit" 9 passed 2026-12-31T15:01:16Z
journal approve "$projet" V3 "$v3_digest"
recette V3 "$v2_digest"

echo; echo "== Journal"; journal show
echo; echo "== Événements : $LOGBOOK_CSV"; cat "$LOGBOOK_CSV"
