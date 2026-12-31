#!/usr/bin/env bash
# Usage : journal.sh submit|build|approve|deployed|label|show ... (détail sans argument)
set -euo pipefail
cd "$(dirname "$0")/.."
jar=target/code212-projets-1.0.0.jar
[[ -f $jar ]] || { echo "Construire d'abord : mvn -B clean verify"; exit 2; }
docker compose -f suivi/compose.yaml up -d --wait --quiet-pull >/dev/null 2>&1 || { echo "PostgreSQL ne démarre pas : docker compose -f suivi/compose.yaml up"; exit 2; }
exec java -cp "$jar" ma.uca.code212.Logbook "$@"
