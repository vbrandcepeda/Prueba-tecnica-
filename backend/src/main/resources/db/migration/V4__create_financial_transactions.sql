CREATE TABLE banking.financial_operations (
    id UUID PRIMARY KEY,
    operation_type VARCHAR(20) NOT NULL,
    source_account_id UUID REFERENCES banking.accounts(id),
    destination_account_id UUID REFERENCES banking.accounts(id),
    amount NUMERIC(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    idempotency_key VARCHAR(100),
    occurred_at TIMESTAMP NOT NULL,
    CONSTRAINT ck_financial_operation_type CHECK (operation_type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER')),
    CONSTRAINT ck_financial_operation_status CHECK (status IN ('COMPLETED', 'FAILED')),
    CONSTRAINT ck_financial_operation_amount CHECK (amount > 0),
    CONSTRAINT ck_financial_operation_transfer_accounts CHECK (
        (operation_type = 'TRANSFER' AND source_account_id IS NOT NULL AND destination_account_id IS NOT NULL)
        OR (operation_type <> 'TRANSFER' AND source_account_id IS NOT NULL)
    )
);

CREATE UNIQUE INDEX uk_financial_operations_idempotency
    ON banking.financial_operations(idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE TABLE banking.financial_movements (
    id UUID PRIMARY KEY,
    operation_id UUID NOT NULL REFERENCES banking.financial_operations(id) ON DELETE RESTRICT,
    account_id UUID NOT NULL REFERENCES banking.accounts(id) ON DELETE RESTRICT,
    movement_type VARCHAR(10) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    balance_after NUMERIC(19, 2) NOT NULL,
    occurred_at TIMESTAMP NOT NULL,
    CONSTRAINT ck_financial_movement_type CHECK (movement_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT ck_financial_movement_amount CHECK (amount > 0)
);

CREATE INDEX idx_financial_operations_source ON banking.financial_operations(source_account_id);
CREATE INDEX idx_financial_operations_destination ON banking.financial_operations(destination_account_id);
CREATE INDEX idx_financial_movements_account ON banking.financial_movements(account_id, occurred_at DESC);
