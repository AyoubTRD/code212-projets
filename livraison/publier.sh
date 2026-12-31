#!/usr/bin/env bash
set -euo pipefail
repo=${REGISTRE:-ghcr.io/ayoubtrd/code212-projets}
[[ $COMMIT_CONSTRUIT =~ ^[a-f0-9]{40}$ && $BUILD_NUMBER =~ ^[0-9]+$ ]]
tag="$repo:$COMMIT_CONSTRUIT-$BUILD_NUMBER"
sha256sum -c code212-projets.sha256
test -s target/bom.json
docker build --build-arg COMMIT="$COMMIT_CONSTRUIT" -t "$tag" .
docker push "$tag" | tee target/push.log
digest=$(awk '/digest: sha256:/ {print $3}' target/push.log)
[[ $digest =~ ^sha256:[a-f0-9]{64}$ ]]
echo "$repo@$digest" > target/image.txt
cat > target/provenance.json <<EOF
{
  "commit": "$COMMIT_CONSTRUIT",
  "buildNumber": $BUILD_NUMBER,
  "image": "$repo",
  "digest": "$digest",
  "jarSha256": "$(cut -d ' ' -f1 code212-projets.sha256)",
  "sbomSha256": "$(sha256sum target/bom.json | cut -d ' ' -f1)"
}
EOF
