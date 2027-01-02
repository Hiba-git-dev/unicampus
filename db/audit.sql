-- Propriétaire distinct du rôle applicatif, y compris pour un administrateur du portail.
CREATE SCHEMA securite;
CREATE TABLE securite.audit (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    instant timestamptz NOT NULL DEFAULT clock_timestamp(),
    acteur text NOT NULL,
    action text NOT NULL,
    cible text NOT NULL,
    resultat text NOT NULL,
    ip text NOT NULL
);
REVOKE ALL ON SCHEMA securite FROM PUBLIC;
GRANT USAGE ON SCHEMA securite TO campus_core;
GRANT INSERT (acteur, action, cible, resultat, ip), SELECT ON securite.audit TO campus_core;
