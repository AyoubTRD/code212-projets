#!/bin/bash
# Usage : collect.sh <chemin/job> <numéro> <dossier de preuves> <étiquette>
D="$(cd "$(dirname "$0")" && pwd)"; set -a; source "$D/.env"; set +a
J="http://127.0.0.1:8090/job/$(echo "$1" | sed "s#/#/job/#g")/$2"; OUT="$D/../preuves/$3"; mkdir -p "$OUT"
A="$JENKINS_ADMIN_ID:$JENKINS_ADMIN_PASSWORD"; F="$OUT/build-$2-$4"
curl -s -u "$A" "$J/consoleText" > "$F.console.txt"
curl -s -u "$A" "$J/api/json" > "$F.json"
curl -s -u "$A" "$J/wfapi/describe" > "$F.stages.json"
echo "== $1 #$2 ($4) : $(jq -r '"\(.result) en \(.duration/1000)s"' "$F.json")"
echo "SHA : $(grep -oE 'Checking out Revision [0-9a-f]{40}' "$F.console.txt" | sort -u | tr '\n' ' ')"
jq -r '.stages[]|"  \(.name): \(.status) \(.durationMillis/1000)s"' "$F.stages.json"
grep -E 'Tests run:.*(Time|Skipped: [0-9]+$)|\[ERROR\]  ' "$F.console.txt" | sort -u | head
