#!/usr/bin/env bash
# Vérifie MS2 une fois « docker compose up » lancé : Eureka, jeton, API par la Gateway, Swagger, Kafka, Prometheus.
# Utilisé aussi par la CI. Changer de port : GATEWAY_PORT=18080 ./verifier.sh
set -euo pipefail
cd "$(dirname "$0")"
gateway="http://localhost:${GATEWAY_PORT:-8080}"

attendre() { # nom, commande
  for _ in $(seq 1 60); do
    if eval "$2" > /dev/null 2>&1; then echo "OK      $1"; return 0; fi
    sleep 3
  done
  echo "ECHEC   $1"; return 1
}

attendre "Keycloak, realm tacautac" "curl -sf http://localhost:8180/realms/tacautac"
attendre "contenu-service UP dans Eureka" "curl -sf http://localhost:8761/eureka/apps/CONTENU-SERVICE | grep -q '<status>UP'"
attendre "Swagger de MS2 par la Gateway" "curl -sf $gateway/docs/contenu | grep -q bearerAuth"
attendre "sans jeton : 401" "test \$(curl -s -o /dev/null -w '%{http_code}' $gateway/api/sujets) = 401"

# comptes de test du realm de développement
docker run --rm --network host -v "$PWD/../../Documentation/postman:/etc/newman:ro" postman/newman:6-alpine \
  run MS2_contenu-service.postman_collection.json --env-var "gateway=$gateway" \
  --env-var utilisateurFormateur=formateur1 --env-var motDePasseFormateur=formateur1 \
  --env-var utilisateurApprenant=apprenant1 --env-var motDePasseApprenant=apprenant1

lire() { docker compose exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic "$1" --from-beginning --max-messages 1 --timeout-ms 20000 2> /dev/null; }
for topic in sujet.cree sujet.archive; do
  message=$(lire $topic) || true
  if [[ "$message" == *sujetId* ]]; then echo "OK      $topic : $message"; else echo "ECHEC   $topic"; exit 1; fi
done
attendre "MS2 suivi par Prometheus" \
  "curl -sf 'http://localhost:9090/api/v1/query?query=up%7Bjob%3D%22contenu-service%22%7D' | grep -q ',\"1\"\]'"
attendre "tableau de bord Grafana" "curl -sf http://localhost:3000/api/dashboards/uid/contenu-service"
echo "Tout est bon."
