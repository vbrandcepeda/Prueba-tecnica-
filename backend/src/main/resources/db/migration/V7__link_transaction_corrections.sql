ALTER TABLE banking.financial_operations
    ADD COLUMN replacement_for_operation_id UUID REFERENCES banking.financial_operations(id),
    ADD COLUMN correction_reason VARCHAR(500);

CREATE UNIQUE INDEX uk_financial_operation_replacement
    ON banking.financial_operations(replacement_for_operation_id)
    WHERE replacement_for_operation_id IS NOT NULL;
