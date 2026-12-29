#!/bin/bash
# Usage : approuver.sh <chemin/job> <numéro> proceedEmpty|abort
# Attend la demande d'approbation du build, puis l'accepte ou la refuse.
D="$(cd "$(dirname "$0")" && pwd)"; set -a; source "$D/.env"; set +a
J="http://127.0.0.1:8090/job/$(echo "$1" | sed "s#/#/job/#g")/$2"; A="$JENKINS_ADMIN_ID:$JENKINS_ADMIN_PASSWORD"
CJ=$(mktemp); trap 'rm -f "$CJ"' EXIT
for _ in $(seq 90); do
  ID=$(curl -s -u "$A" "$J/wfapi/pendingInputActions" | jq -r '.[0].id // empty' 2>/dev/null); [ -n "$ID" ] && break; sleep 2
done
[ -n "$ID" ] || { echo "aucune approbation en attente"; exit 1; }
[ "$3" = attendre ] && { echo "en attente : $ID"; exit 0; }
CR=$(curl -s -u "$A" -c "$CJ" http://127.0.0.1:8090/crumbIssuer/api/json | jq -r .crumb)
curl -s -o /dev/null -w "$3 : HTTP %{http_code}\n" -u "$A" -b "$CJ" -H "Jenkins-Crumb: $CR" -X POST "$J/input/$ID/$3"
