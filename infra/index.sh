#!/bin/bash
# Usage : index.sh <étiquette> — indexation manuelle du Multibranch ; enregistre le journal.
D="$(cd "$(dirname "$0")" && pwd)"; set -a; source "$D/.env"; set +a
J=http://127.0.0.1:8090/job/reservations-multibranch; A="$JENKINS_ADMIN_ID:$JENKINS_ADMIN_PASSWORD"; mkdir -p "$D/../preuves/tp3"
CJ=$(mktemp); trap 'rm -f "$CJ"' EXIT
CR=$(curl -s -u "$A" -c "$CJ" http://127.0.0.1:8090/crumbIssuer/api/json | jq -r .crumb)
curl -s -o /dev/null -w 'indexation demandée : HTTP %{http_code}\n' -u "$A" -b "$CJ" -H "Jenkins-Crumb: $CR" -X POST "$J/build?delay=0"
for _ in $(seq 60); do sleep 2; curl -s -u "$A" "$J/indexing/consoleText" | grep -q "^Finished:" && break; done
curl -s -u "$A" "$J/indexing/consoleText" | tee "$D/../preuves/tp3/indexation-$1.txt"
