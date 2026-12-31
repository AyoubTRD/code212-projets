#!/usr/bin/env bash
set -euo pipefail
image=$(cat target/image.txt)
autre=$(docker image inspect --format '{{index .RepoDigests 0}}' eclipse-temurin:17-jre-jammy)
[[ $autre == *@sha256:* ]]
code=0
bash livraison/verifier.sh "$image" "${image%@*}@${autre#*@}" "$COMMIT_CONSTRUIT" >target/refus.log || code=$?
cat target/refus.log
[[ $code == 3 ]]
bash livraison/verifier.sh "$image" "$image" "$COMMIT_CONSTRUIT" | tee target/accord.log
id=$(docker run -d "$image")
trap 'docker rm -f "$id" >/dev/null' EXIT
for i in {1..20}; do
    if [[ $(docker inspect -f '{{.State.Health.Status}}' "$id") == healthy ]]; then
        echo "GET /health OK $image" | tee -a target/accord.log
        exit 0
    fi
    sleep 1
done
docker logs "$id"
exit 1
