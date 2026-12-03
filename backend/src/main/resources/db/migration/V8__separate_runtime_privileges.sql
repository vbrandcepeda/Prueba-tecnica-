ALTER TABLE banking.financial_operations
    ADD COLUMN initiated_by VARCHAR(100);

UPDATE banking.financial_operations
SET initiated_by = 'legacy'
WHERE initiated_by IS NULL;

ALTER TABLE banking.financial_operations
    ALTER COLUMN initiated_by SET NOT NULL;

GRANT USAGE ON SCHEMA banking TO banking_runtime;
REVOKE ALL ON ALL TABLES IN SCHEMA banking FROM PUBLIC;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA banking FROM PUBLIC;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA banking FROM PUBLIC;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA banking TO banking_runtime;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA banking TO banking_runtime;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA banking TO banking_runtime;

REVOKE INSERT, UPDATE, DELETE ON banking.flyway_schema_history FROM banking_runtime;
REVOKE UPDATE, DELETE ON banking.financial_operations FROM banking_runtime;
REVOKE UPDATE, DELETE ON banking.financial_movements FROM banking_runtime;

ALTER DEFAULT PRIVILEGES FOR ROLE banking_migrator IN SCHEMA banking
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO banking_runtime;
ALTER DEFAULT PRIVILEGES FOR ROLE banking_migrator IN SCHEMA banking
    GRANT USAGE, SELECT ON SEQUENCES TO banking_runtime;
ALTER DEFAULT PRIVILEGES FOR ROLE banking_migrator IN SCHEMA banking
    REVOKE EXECUTE ON FUNCTIONS FROM PUBLIC;
ALTER DEFAULT PRIVILEGES FOR ROLE banking_migrator IN SCHEMA banking
    GRANT EXECUTE ON FUNCTIONS TO banking_runtime;
