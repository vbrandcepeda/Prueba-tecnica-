CREATE TABLE banking.customers (
    id UUID PRIMARY KEY,
    identification_type VARCHAR(50) NOT NULL,
    identification_number VARCHAR(50) NOT NULL,
    first_names VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(254),
    birth_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_customers_identification UNIQUE (identification_type, identification_number),
    CONSTRAINT ck_customers_first_names_length CHECK (length(trim(first_names)) >= 2),
    CONSTRAINT ck_customers_last_name_length CHECK (length(trim(last_name)) >= 2)
);
