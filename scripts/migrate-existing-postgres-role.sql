\set ON_ERROR_STOP on
\getenv app_user BANKING_APP_USER
\getenv app_password BANKING_APP_PASSWORD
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
   AND :'legacy_user' <> :'app_user'
   AND :'admin_user' <> :'app_user' AS roles_are_distinct
\gset
\if :roles_are_distinct
\else
    \echo 'Legacy, administration, and application roles must be distinct.'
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
    ALTER ROLE :"admin_user" WITH
        LOGIN
        SUPERUSER
        PASSWORD :'admin_password';
\else
    CREATE ROLE :"admin_user" WITH
        LOGIN
        SUPERUSER
        PASSWORD :'admin_password';
\endif

SELECT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'app_user') AS app_role_exists \gset
\if :app_role_exists
    ALTER ROLE :"app_user" WITH
        LOGIN
        PASSWORD :'app_password'
        NOSUPERUSER
        NOCREATEDB
        NOCREATEROLE
        NOREPLICATION;
\else
    CREATE ROLE :"app_user" WITH
        LOGIN
        PASSWORD :'app_password'
        NOSUPERUSER
        NOCREATEDB
        NOCREATEROLE
        NOREPLICATION;
\endif

SELECT format('REVOKE %I FROM %I', granted.rolname, :'app_user')
FROM pg_auth_members membership
JOIN pg_roles granted ON granted.oid = membership.roleid
WHERE membership.member = (SELECT oid FROM pg_roles WHERE rolname = :'app_user')
\gexec

ALTER DATABASE :"database_name" OWNER TO :"admin_user";
GRANT CREATE ON DATABASE :"database_name" TO :"app_user";
ALTER SCHEMA banking OWNER TO :"app_user";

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
    :'app_user'
)
FROM pg_class c
JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'banking'
  AND c.relkind IN ('r', 'p', 'v', 'm', 'S', 'f')
  AND c.relowner = (SELECT oid FROM pg_roles WHERE rolname = :'legacy_user')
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
    :'app_user'
)
FROM pg_proc p
JOIN pg_namespace n ON n.oid = p.pronamespace
WHERE n.nspname = 'banking'
  AND p.prokind IN ('f', 'p', 'w', 'a')
  AND p.proowner = (SELECT oid FROM pg_roles WHERE rolname = :'legacy_user')
\gexec

ALTER ROLE :"legacy_user" NOLOGIN;

COMMIT;
