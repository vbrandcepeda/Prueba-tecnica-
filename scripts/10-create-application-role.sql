\getenv app_user BANKING_APP_USER
\getenv app_password BANKING_APP_PASSWORD
\getenv database_name POSTGRES_DB

CREATE ROLE :"app_user" WITH
    LOGIN
    PASSWORD :'app_password'
    NOSUPERUSER
    NOCREATEDB
    NOCREATEROLE
    NOREPLICATION;

CREATE SCHEMA banking AUTHORIZATION :"app_user";
GRANT CREATE ON DATABASE :"database_name" TO :"app_user";
