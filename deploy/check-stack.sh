#!/usr/bin/env bash
set -euo pipefail
base=https://localhost:8443
auth=http://localhost:8180/realms/unicampus/protocol/openid-connect/token
jeton=$(curl -fsS "$auth" -d grant_type=password -d client_id=unicampus-demo \
    --data-urlencode 'username=etudiant2@unicampus.test' --data-urlencode "password=$DEMO_PASSWORD" | jq -er .access_token)
id="CI-$RANDOM-$$"
reponse=0
for i in {1..20}; do
    if curl -kfSs -H "Authorization: Bearer $jeton" -H "X-Correlation-Id: $id" \
        "$base/notification/api/v1/notifications" >/dev/null; then reponse=1; break; fi
    sleep 3
done
test "$reponse" = 1 || { echo "La requête corrélée a échoué"; exit 1; }
for service in gateway notification-service; do
    docker compose logs --no-log-prefix "$service" | grep -F "$id" >/dev/null
done
curl -fsS -u "admin:$GRAFANA_PASSWORD" http://localhost:3000/api/dashboards/uid/unicampus | \
    jq -e '.dashboard.panels | length >= 4'
for i in {1..12}; do
    if curl -fsS http://localhost:9090/api/v1/targets | \
        jq -e '(.data.activeTargets | length >= 9) and all(.data.activeTargets[]; .health == "up")' >/dev/null &&
        curl -fsSG http://localhost:9090/api/v1/query --data-urlencode query=campus_jms_messages | \
        jq -e '.data.result | length >= 3' >/dev/null; then
        echo "Cibles Prometheus et compteurs JMS présents"
        exit 0
    fi
    sleep 5
done
exit 1
