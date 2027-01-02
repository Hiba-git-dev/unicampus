#!/usr/bin/env bash
# À exécuter seulement dans le projet Compose jetable des tests.
set -euo pipefail
[ "${E4_TEST_ISOLE:-}" = 1 ] || { echo "Projet de test isolé requis"; exit 2; }
for service in core gateway discovery-service config-service library-service internship-service tuition-service notification-service ministere-service; do
    uid=$(docker compose exec -T "$service" id -u)
    if ! [[ "$uid" =~ ^[1-9][0-9]*$ ]]; then
        echo "::error::Utilisateur non-root attendu pour $service"
        exit 1
    fi
    echo "$service fonctionne avec l’UID $uid"
done
preuve="verification-$RANDOM-$$"
compter() {
    docker compose exec -T postgres sh -ec 'psql -U "$POSTGRES_USER" -d core -At' <<'SQL'
SELECT (SELECT count(*) FROM etablissements), (SELECT count(*) FROM enseignants), (SELECT count(*) FROM etudiants);
SQL
}
test "$(compter)" = '4|30|500'
docker compose exec -T core sh -ec '
    test "$UNICAMPUS_UPLOAD_DIR" = /opt/jboss/wildfly/standalone/data/uploads
    set -C
    printf "%s" "$1" > "$UNICAMPUS_UPLOAD_DIR/$1"
' sh "$preuve"
docker compose up --force-recreate --no-deps --wait --wait-timeout 180 core
docker compose exec -T core sh -ec '
    test "$(cat "$UNICAMPUS_UPLOAD_DIR/$1")" = "$1"
    rm -- "$UNICAMPUS_UPLOAD_DIR/$1"
' sh "$preuve"
test "$(compter)" = '4|30|500'
echo 'Volume non-root et données de démonstration vérifiés.'
