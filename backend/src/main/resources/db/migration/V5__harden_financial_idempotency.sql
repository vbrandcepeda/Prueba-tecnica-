ALTER TABLE banking.financial_operations
    ADD COLUMN idempotency_hash VARCHAR(64);

CREATE UNIQUE INDEX uk_financial_operations_key_hash
    ON banking.financial_operations(idempotency_key, idempotency_hash)
    WHERE idempotency_key IS NOT NULL;
