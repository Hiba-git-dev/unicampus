#!/bin/sh
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
    -v core_pwd="$CORE_DB_PASSWORD" -v app_pwd="$APP_DB_PASSWORD" -v kc_pwd="$KEYCLOAK_DB_PASSWORD" <<'SQL'
CREATE ROLE campus_core LOGIN PASSWORD :'core_pwd';
CREATE ROLE campus_services LOGIN PASSWORD :'app_pwd';
CREATE ROLE campus_identity LOGIN PASSWORD :'kc_pwd';
CREATE DATABASE core;
CREATE DATABASE library OWNER campus_services;
CREATE DATABASE internship OWNER campus_services;
CREATE DATABASE tuition OWNER campus_services;
CREATE DATABASE keycloak OWNER campus_identity;
\connect core
GRANT USAGE, CREATE ON SCHEMA public TO campus_core;
\i /opt/unicampus/audit.sql
SQL
