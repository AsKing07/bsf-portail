-- BSF-53 — Droits du compte applicatif (moindre privilège, RG-19).
--
-- Deux comptes PostgreSQL :
--   - le compte de MIGRATION (DB_MIGRATION_USER) possède les tables et exécute Flyway ;
--   - le compte APPLICATIF (DB_USER, placeholder ${appRole}) est celui du back-end : il lit, insère et met à jour,
--     il ne supprime JAMAIS rien et ne change pas le schéma.
-- Le compte applicatif est créé hors des migrations (environnement local : BSF-52 ; hébergement : ADR-006),
-- parce que créer un compte demande un mot de passe, et qu'aucun secret n'entre dans le dépôt (D-038).
-- Si ce compte n'existe pas, cette migration échoue : c'est voulu, une erreur de configuration doit se voir.

GRANT USAGE ON SCHEMA public TO ${appRole};

GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA public TO ${appRole};
REVOKE DELETE, TRUNCATE ON ALL TABLES IN SCHEMA public FROM ${appRole};

-- Données de référence : lecture seule.
REVOKE INSERT, UPDATE ON program FROM ${appRole};
-- Historique immuable : on y ajoute, on n'y modifie rien (les triggers de V3 le garantissent aussi).
REVOKE UPDATE ON decision, comment FROM ${appRole};
-- Table de suivi de Flyway : l'application n'a pas à la lire ni à l'écrire.
REVOKE ALL ON ${flyway:table} FROM ${appRole};

-- Les tables des prochaines migrations recevront les mêmes droits de base, sans DELETE.
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE ON TABLES TO ${appRole};
