CREATE ROLE banking_runtime WITH
    LOGIN
    PASSWORD 'banking_local_only'
    NOSUPERUSER
    NOCREATEDB
    NOCREATEROLE
    NOREPLICATION;

CREATE SCHEMA banking AUTHORIZATION banking_runtime;
GRANT CREATE ON DATABASE banking_core TO banking_runtime;
