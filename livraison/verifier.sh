#!/usr/bin/env bash
set -euo pipefail
# Référence attendue issue du build, puis référence proposée à la promotion.
[[ $1 =~ ^[^@[:space:]]+@sha256:[0-9a-f]{64}$ ]] || exit 2
if [[ $1 != "$2" ]]; then
    echo "REFUS attendu=$1 proposé=$2"
    exit 3
fi
docker pull "$2"
revision=$(docker image inspect --format '{{index .Config.Labels "org.opencontainers.image.revision"}}' "$2")
[[ $3 =~ ^[0-9a-f]{40}$ && $revision == "$3" ]] || exit 4
echo "ACCEPTÉ $2 commit=$revision"
