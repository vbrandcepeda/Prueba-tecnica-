\set ON_ERROR_STOP on
\getenv runtime_user BANKING_APP_USER
\getenv runtime_password BANKING_APP_PASSWORD
\getenv migrator_user MIGRATION_DB_USER
\getenv migrator_password MIGRATION_DB_PASSWORD
\getenv admin_user POSTGRES_USER
\getenv admin_password POSTGRES_PASSWORD
\getenv legacy_user POSTGRES_LEGACY_USER
\getenv database_name POSTGRES_DB

SELECT current_database() = :'database_name' AS is_expected_database \gset
\if :is_expected_database
\else
    \echo 'Run this migration against the configured application database.'
    \quit 1
\endif

SELECT rolsuper AS is_superuser
FROM pg_roles
WHERE rolname = current_user
\gset
\if :is_superuser
\else
    \echo 'Run this migration as a PostgreSQL superuser.'
    \quit 1
\endif

SELECT :'legacy_user' <> :'admin_user'
   AND :'legacy_user' <> :'runtime_user'
   AND :'legacy_user' <> :'migrator_user'
   AND :'admin_user' <> :'runtime_user'
   AND :'admin_user' <> :'migrator_user'
   AND :'runtime_user' <> :'migrator_user' AS roles_are_distinct
\gset
\if :roles_are_distinct
\else
    \echo 'Legacy, administration, migration, and runtime roles must be distinct.'
    \quit 1
\endif

SELECT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'legacy_user') AS legacy_role_exists \gset
\if :legacy_role_exists
\else
    \echo 'The configured legacy bootstrap role does not exist.'
    \quit 1
\endif

SELECT EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = 'banking') AS banking_schema_exists \gset
\if :banking_schema_exists
\else
    \echo 'The banking application schema does not exist in this database.'
    \quit 1
\endif

BEGIN;

SELECT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'admin_user') AS admin_role_exists \gset
\if :admin_role_exists
    ALTER ROLE :"admin_user" WITH LOGIN SUPERUSER PASSWORD :'admin_password';
\else
    CREATE ROLE :"admin_user" WITH LOGIN SUPERUSER PASSWORD :'admin_password';
\endif

SELECT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'migrator_user') AS migrator_role_exists \gset
\if :migrator_role_exists
    ALTER ROLE :"migrator_user" WITH
        LOGIN PASSWORD :'migrator_password'
        NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION;
\else
    CREATE ROLE :"migrator_user" WITH
        LOGIN PASSWORD :'migrator_password'
        NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION;
\endif

SELECT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'runtime_user') AS runtime_role_exists \gset
\if :runtime_role_exists
    ALTER ROLE :"runtime_user" WITH
        LOGIN PASSWORD :'runtime_password'
        NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION;
\else
    CREATE ROLE :"runtime_user" WITH
        LOGIN PASSWORD :'runtime_password'
        NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION;
\endif

SELECT format('REVOKE %I FROM %I', granted.rolname, :'runtime_user')
FROM pg_auth_members membership
JOIN pg_roles granted ON granted.oid = membership.roleid
WHERE membership.member = (SELECT oid FROM pg_roles WHERE rolname = :'runtime_user')
\gexec

SELECT format('REVOKE %I FROM %I', granted.rolname, :'migrator_user')
FROM pg_auth_members membership
JOIN pg_roles granted ON granted.oid = membership.roleid
WHERE membership.member = (SELECT oid FROM pg_roles WHERE rolname = :'migrator_user')
\gexec

ALTER DATABASE :"database_name" OWNER TO :"admin_user";
GRANT CONNECT, CREATE ON DATABASE :"database_name" TO :"migrator_user";
GRANT CONNECT ON DATABASE :"database_name" TO :"runtime_user";
REVOKE CREATE ON DATABASE :"database_name" FROM :"runtime_user";
REVOKE CREATE ON DATABASE :"database_name" FROM PUBLIC;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;

ALTER SCHEMA banking OWNER TO :"migrator_user";

-- Transfer only application objects; the legacy bootstrap role owns system catalogs.
SELECT format(
    'ALTER %s %I.%I OWNER TO %I',
    CASE c.relkind
        WHEN 'r' THEN 'TABLE'
        WHEN 'p' THEN 'TABLE'
        WHEN 'v' THEN 'VIEW'
        WHEN 'm' THEN 'MATERIALIZED VIEW'
        WHEN 'S' THEN 'SEQUENCE'
        WHEN 'f' THEN 'FOREIGN TABLE'
    END,
    n.nspname,
    c.relname,
    :'migrator_user'
)
FROM pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'banking'
  AND c.relkind IN ('r', 'p', 'v', 'm', 'S', 'f')
  AND c.relowner IN (
      SELECT oid FROM pg_roles WHERE rolname IN (:'legacy_user', :'runtime_user')
  )
  AND (
      c.relkind <> 'S'
      OR NOT EXISTS (
          SELECT 1
          FROM pg_depend d
          WHERE d.classid = 'pg_class'::regclass
            AND d.objid = c.oid
            AND d.refclassid = 'pg_class'::regclass
            AND d.deptype IN ('a', 'i')
      )
  )
\gexec

SELECT format(
    'ALTER %s %I.%I(%s) OWNER TO %I',
    CASE p.prokind
        WHEN 'p' THEN 'PROCEDURE'
        WHEN 'a' THEN 'AGGREGATE'
        ELSE 'FUNCTION'
    END,
    n.nspname,
    p.proname,
    pg_get_function_identity_arguments(p.oid),
    :'migrator_user'
)
FROM pg_proc p
JOIN pg_namespace n ON n.oid = p.pronamespace
WHERE n.nspname = 'banking'
  AND p.prokind IN ('f', 'p', 'w', 'a')
  AND p.proowner IN (
      SELECT oid FROM pg_roles WHERE rolname IN (:'legacy_user', :'runtime_user')
  )
\gexec

REVOKE CREATE ON SCHEMA banking FROM :"runtime_user";
REVOKE ALL ON ALL TABLES IN SCHEMA banking FROM :"runtime_user";
REVOKE ALL ON ALL SEQUENCES IN SCHEMA banking FROM :"runtime_user";
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA banking FROM :"runtime_user";
REVOKE ALL ON ALL TABLES IN SCHEMA banking FROM PUBLIC;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA banking FROM PUBLIC;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA banking FROM PUBLIC;
GRANT USAGE ON SCHEMA banking TO :"runtime_user";
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA banking TO :"runtime_user";
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA banking TO :"runtime_user";
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA banking TO :"runtime_user";

REVOKE INSERT, UPDATE, DELETE ON banking.flyway_schema_history FROM :"runtime_user";
REVOKE UPDATE, DELETE ON banking.financial_operations FROM :"runtime_user";
REVOKE UPDATE, DELETE ON banking.financial_movements FROM :"runtime_user";

ALTER DEFAULT PRIVILEGES FOR ROLE :"migrator_user" IN SCHEMA banking
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO :"runtime_user";
ALTER DEFAULT PRIVILEGES FOR ROLE :"migrator_user" IN SCHEMA banking
    GRANT USAGE, SELECT ON SEQUENCES TO :"runtime_user";
ALTER DEFAULT PRIVILEGES FOR ROLE :"migrator_user" IN SCHEMA banking
    REVOKE EXECUTE ON FUNCTIONS FROM PUBLIC;
ALTER DEFAULT PRIVILEGES FOR ROLE :"migrator_user" IN SCHEMA banking
    GRANT EXECUTE ON FUNCTIONS TO :"runtime_user";

ALTER ROLE :"legacy_user" NOLOGIN;

COMMIT;

SELECT NOT has_database_privilege(:'runtime_user', :'database_name', 'CREATE')
   AND NOT EXISTS (
       SELECT 1
       FROM pg_auth_members
       WHERE member = (SELECT oid FROM pg_roles WHERE rolname = :'runtime_user')
   ) AS runtime_privileges_are_restricted
\gset
\if :runtime_privileges_are_restricted
\else
    \echo 'Runtime role still has database CREATE or inherited role memberships.'
    \quit 1
\endif
