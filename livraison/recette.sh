#!/usr/bin/env bash
set -euo pipefail
# Exécuter depuis la racine. Utiliser deux archives du même build approuvé.
action=${1:?preparer ou deployer}
attendue=$(cat "${2:?fichier promotion.txt}")
commit=${3:?SHA complet}
manifest=livraison/image.txt
case "$action" in
    preparer)
        bash livraison/verifier.sh "$attendue" "$attendue" "$commit"
        printf '%s\n' "$attendue" > "$manifest"
        git diff -- "$manifest"
        exit 0 ;;
    deployer)
        git diff --exit-code HEAD -- livraison/
        IMAGE_RECETTE=$(git show "HEAD:$manifest")
        export IMAGE_RECETTE
        bash livraison/verifier.sh "$attendue" "$IMAGE_RECETTE" "$commit" ;;
    *) exit 2 ;;
esac
compose=(docker compose -p code212-recette -f livraison/compose.yaml)
"${compose[@]}" up -d --no-build
id=$("${compose[@]}" ps -q application)
[[ $(docker inspect -f '{{.Image}}' "$id") == "$(docker image inspect -f '{{.Id}}' "$IMAGE_RECETTE")" ]]
mkdir -p target
for i in {1..30}; do
    if [[ $(docker inspect -f '{{.State.Health.Status}}' "$id") == healthy ]]; then
        status=$(curl -sS --max-time 3 -o target/health.txt -w '%{http_code}' http://127.0.0.1:8212/health)
        [[ $status == 200 && $(cat target/health.txt) == ok ]] || exit 1
        echo "$(date -u +%FT%TZ) git=$(git rev-parse HEAD) image=$IMAGE_RECETTE GET /health HTTP 200 ok"
        exit 0
    fi
    sleep 1
done
"${compose[@]}" logs application
exit 1
