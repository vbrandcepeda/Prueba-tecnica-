CREATE TABLE banking.accounts (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES banking.customers(id) ON DELETE RESTRICT,
    account_number VARCHAR(10) NOT NULL,
    account_type VARCHAR(10) NOT NULL,
    status VARCHAR(10) NOT NULL,
    balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    available_balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    gmf_exempt BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_accounts_number UNIQUE (account_number),
    CONSTRAINT ck_accounts_type CHECK (account_type IN ('SAVINGS', 'CHECKING')),
    CONSTRAINT ck_accounts_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'CANCELLED')),
    CONSTRAINT ck_accounts_number_digits CHECK (account_number ~ '^(53|33)[0-9]{8}$'),
    CONSTRAINT ck_accounts_type_prefix CHECK (
        (account_type = 'SAVINGS' AND account_number LIKE '53%')
        OR (account_type = 'CHECKING' AND account_number LIKE '33%')
    ),
    CONSTRAINT ck_savings_balance_nonnegative CHECK (account_type <> 'SAVINGS' OR balance >= 0),
    CONSTRAINT ck_savings_available_nonnegative CHECK (account_type <> 'SAVINGS' OR available_balance >= 0)
);

CREATE INDEX idx_accounts_customer_id ON banking.accounts(customer_id);
