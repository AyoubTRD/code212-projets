#!/bin/bash
# Usage : build.sh <chemin/job> <dossier de preuves> <étiquette>
# Lance un build, attend sa fin, enregistre console + résumé JSON.
set -uo pipefail
D="$(cd "$(dirname "$0")" && pwd)"; set -a; source "$D/.env"; set +a
J="$JENKINS_PUBLIC_URL/job/$(echo "$1" | sed "s#/#/job/#g")"; OUT="$D/../preuves/$2"; mkdir -p "$OUT"
A="$JENKINS_ADMIN_ID:$JENKINS_ADMIN_PASSWORD"; CJ=$(mktemp); trap 'rm -f "$CJ"' EXIT
N=$(curl -s -u "$A" "$J/api/json" | jq .nextBuildNumber)
CR=$(curl -s -u "$A" -c "$CJ" "$JENKINS_PUBLIC_URL/crumbIssuer/api/json" | jq -r .crumb)
curl -fsS -u "$A" -b "$CJ" -H "Jenkins-Crumb: $CR" -X POST "$J/build?delay=0sec" -o /dev/null || exit 1
until curl -s -u "$A" "$J/$N/api/json" 2>/dev/null | jq -e '.building==false' >/dev/null 2>&1; do sleep 2; done
"$D/collect.sh" "$1" "$N" "$2" "$3"
