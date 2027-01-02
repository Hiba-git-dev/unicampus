#!/usr/bin/env bash
set -euo pipefail
# Donner à chaque requête une durée bornée, même si Eureka est en cours de mise à jour.
requete() { curl --connect-timeout 4 --max-time 10 "$@"; }
base=https://localhost:8443
auth=http://localhost:8180/realms/unicampus/protocol/openid-connect/token
jeton=$(requete -fsS "$auth" -d grant_type=password -d client_id=unicampus-demo \
    --data-urlencode 'username=etudiant2@unicampus.test' --data-urlencode "password=$DEMO_PASSWORD" | jq -er .access_token)
id="CI-$RANDOM-$$"
reponse=0
limite=$((SECONDS + 90))
while (( SECONDS < limite )); do
    if requete -kfSs -H "Authorization: Bearer $jeton" -H "X-Correlation-Id: $id" \
        "$base/notification/api/v1/notifications" >/dev/null; then reponse=1; break; fi
    sleep 3
done
if [ "$reponse" != 1 ]; then
    echo "::error::La route notification n’a pas répondu en 90 secondes"
    docker compose exec -T gateway wget -qO- --header='Accept: application/json' \
        http://discovery-service:8761/eureka/apps/NOTIFICATION-SERVICE | \
        jq -r '.application.instance[] | [.hostName, .status] | @tsv' || true
    exit 1
fi
for service in gateway notification-service; do
    docker compose logs --no-log-prefix "$service" | grep -F "$id" >/dev/null || {
        echo "::error::Corrélation absente dans $service"
        exit 1
    }
done
requete -fsS -u "admin:$GRAFANA_PASSWORD" http://localhost:3000/api/dashboards/uid/unicampus | \
    jq -e '.dashboard.panels | length >= 4'
for i in {1..12}; do
    if requete -fsS http://localhost:9090/api/v1/targets | \
        jq -e '(.data.activeTargets | length >= 9) and all(.data.activeTargets[]; .health == "up")' >/dev/null &&
        requete -fsSG http://localhost:9090/api/v1/query --data-urlencode query=campus_jms_messages | \
        jq -e '.data.result | length >= 3' >/dev/null; then
        echo "Cibles Prometheus et compteurs JMS présents"
        exit 0
    fi
    sleep 5
done
requete -fsS http://localhost:9090/api/v1/targets | \
    jq -r '.data.activeTargets[] | [.labels.instance, .health, .lastError] | @tsv'
echo "::error::Les neuf applications et les trois compteurs JMS sont requis"
exit 1
