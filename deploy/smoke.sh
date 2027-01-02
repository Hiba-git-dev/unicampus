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
verifier 200 etudiants/1/dossier "$eleve"
verifier 403 etudiants/2/dossier "$eleve"
verifier 403 etudiants/1/dossier "$(token comptable)"
verifier 403 etudiants/1/dossier "$(token bibliothecaire)"
verifier 403 etudiants/1/dossier "$service"
verifier 403 notes/etudiants/1/semestres/1 "$service"
verifier 403 administration/audit/export "$eleve"
verifier 403 administration/delegations "$eleve" -H 'Content-Type: application/json' \
    -d "{\"moduleId\":1,\"delegueId\":502,\"debut\":\"$(date -u -d tomorrow +%F)\",\"jours\":1}"
curl -kfsS -H "Authorization: Bearer $prof" "$base/etudiants/1" | jq -e '.cin == null and .telephone == null'
verifier 403 etudiants/1 "$(token prof2)"
verifier 403 etudiants/2 "$eleve"
verifier 403 administration/audit "$eleve"
verifier 403 notes/etudiants/1/semestres/1 "$admin"
verifier 200 administration/audit "$admin"
verifier 403 administration/etablissements "$eleve"
verifier 403 administration/filieres "$prof"
curl -kfsS --max-time 15 -H "Authorization: Bearer $admin" "$base/administration/etablissements" | \
    jq -e 'length == 4 and all(.[]; .id != null and .code != null and .nom != null)'
verifier 200 administration/filieres "$admin"
verifier 201 administration/delegations "$prof" -H 'Content-Type: application/json' \
    -d "{\"moduleId\":1,\"delegueId\":502,\"debut\":\"$(TZ=Africa/Casablanca date +%F)\",\"jours\":2}"
verifier 200 etudiants/1 "$(token prof2)"
verifier 403 etudiants/2 "$(token prof2)"
curl -kfsS -H "Authorization: Bearer $admin" "$base/administration/audit" | \
    jq -e 'any(.[]; .resultat == "REFUS") and any(.[]; .action == "Administration.deleguer")'

verifier 201 notes "$(token prof2)" -H 'Content-Type: application/json' \
    -d '{"etudiantId":1,"moduleId":1,"session":"NORMALE","valeur":13}'
curl -kfsS -H "Authorization: Bearer $eleve" "$base/notes/etudiants/1/semestres/1" | jq -e 'length == 0'
verifier 403 notes "$admin" -H 'Content-Type: application/json' \
    -d '{"etudiantId":1,"moduleId":1,"session":"NORMALE","valeur":12}'
verifier 200 administration/audit/export "$admin"
verifier 200 deliberations/etudiants/1/semestres/1 "$(token responsable)" -X POST
curl -kfsS -H "Authorization: Bearer $eleve" "$base/notes/etudiants/1/semestres/1" | jq -e 'length == 1 and .[0].validee'
verifier 409 notes "$prof" -H 'Content-Type: application/json' \
    -d '{"etudiantId":1,"moduleId":1,"session":"NORMALE","valeur":15}'
verifier 200 documents/etudiants/1/semestres/1/releve "$eleve"
verifier 403 documents/etudiants/1/semestres/1/releve "$admin"
verifier 415 'etudiants/1/pieces?type=AUTRE' "$eleve" -H 'Content-Type: application/pdf' --data-binary 'invalide'
verifier 415 'etudiants/1/pieces?type=AUTRE' "$eleve" -H 'Content-Type: application/pdf' --data-binary '%PDF-1.4 incomplet'
piece=$(mktemp)
trap 'rm -f -- "$piece"' EXIT
curl -kfsS -H "Authorization: Bearer $eleve" "$base/documents/etudiants/1/semestres/1/releve" -o "$piece"
verifier 201 'etudiants/1/pieces?type=AUTRE' "$eleve" -H 'Content-Type: application/pdf' \
    -H 'X-Filename: piece.pdf' --data-binary "@$piece"
curl -kfsS -H "Authorization: Bearer $admin" "$base/administration/audit?resultat=REFUS" | \
    jq -e 'length > 0 and all(.[]; .resultat == "REFUS" and .acteur != "anonyme" and .ip != null)'
# Sujet encore inutilisé dans ce test : le 101e appel seul doit être limité.
agent=$(token scolarite)
for n in {1..100}; do verifier 200 etudiants/1 "$agent" >/dev/null; done
verifier 429 etudiants/1 "$agent"
verifier 200 etudiants/1 "$eleve"
