#!/usr/bin/env bash
# Vérifications de bout en bout sur une base de démonstration neuve.
set -euo pipefail
base=https://localhost:8443/core/api/v1
oidc=http://localhost:8180/realms/unicampus/protocol/openid-connect/token
token() {
    curl -fsS "$oidc" -d grant_type=password -d client_id=unicampus-demo \
        --data-urlencode "username=$1@unicampus.test" --data-urlencode "password=$DEMO_PASSWORD" | jq -er .access_token
}
verifier() {
    local attendu=$1 route=$2 jeton=$3
    shift 3
    local statut
    statut=$(curl --max-time 15 -ksS -o /dev/null -w '%{http_code}' \
        -H "Authorization: Bearer $jeton" "$base/$route" "$@")
    printf '%s -> %s (attendu %s)\n' "$route" "$statut" "$attendu"
    test "$statut" = "$attendu"
}
test "$(curl -ksS -o /dev/null -w '%{http_code}' "$base/etudiants/1")" = 401
eleve=$(token etudiant1)
admin=$(token admin)
prof=$(token prof1)
service=$(curl -fsS "$oidc" -d grant_type=client_credentials -d client_id=unicampus-services \
    --data-urlencode "client_secret=$SERVICE_CLIENT_SECRET" | jq -er .access_token)
verifier 200 etudiants/1 "$service"
verifier 200 etudiants/1 "$eleve"
verifier 403 etudiants/2 "$eleve"
verifier 403 administration/audit "$eleve"
verifier 403 notes/etudiants/1/semestres/1 "$admin"
verifier 200 administration/audit "$admin"
verifier 201 administration/delegations "$prof" -H 'Content-Type: application/json' \
    -d "{\"moduleId\":1,\"delegueId\":502,\"debut\":\"$(date -u +%F)\",\"jours\":2}"
verifier 200 etudiants/1 "$(token prof2)"
verifier 403 etudiants/2 "$(token prof2)"
curl -kfsS -H "Authorization: Bearer $admin" "$base/administration/audit" | \
    jq -e 'any(.[]; .resultat == "REFUS") and any(.[]; .action == "Administration.deleguer")'
