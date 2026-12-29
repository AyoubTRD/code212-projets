#!/bin/bash
# Configure SonarQube : mot de passe admin, projet, jeton d'analyse, webhook vers Jenkins.
set -euo pipefail
cd "$(dirname "$0")"; set -a; source .env; set +a
U=http://127.0.0.1:9001
curl -fsS -u admin:admin -X POST "$U/api/users/change_password" --data-urlencode login=admin --data-urlencode previousPassword=admin --data-urlencode "password=$SONAR_ADMIN_PASSWORD" || echo "mot de passe déjà changé"
A="admin:$SONAR_ADMIN_PASSWORD"
curl -fsS -u "$A" -X POST "$U/api/projects/create" -d project=code212-projets -d name=code212-projets -d mainBranch=main | jq -c .project
T=$(curl -fsS -u "$A" -X POST "$U/api/user_tokens/generate" -d name=jenkins -d type=PROJECT_ANALYSIS_TOKEN -d projectKey=code212-projets | jq -r .token)
sed -i.bak "s/^SONAR_TOKEN=.*/SONAR_TOKEN=$T/" .env && rm .env.bak
# SonarQube bloque par défaut les webhooks vers des adresses privées : autoriser le seul réseau Docker du projet.
NET=$(docker network inspect code212-projets_default --format '{{(index .IPAM.Config 0).Subnet}}')
curl -fsS -u "$A" -X POST "$U/api/settings/set" -d key=sonar.validateWebhooks.allowedAddresses --data-urlencode "values=$NET"
curl -fsS -u "$A" -X POST "$U/api/webhooks/create" -d name=jenkins -d url=http://jenkins:8080/sonarqube-webhook/ -d "secret=$SONAR_WEBHOOK_SECRET" | jq -c '.webhook|{name,url,hasSecret}'
