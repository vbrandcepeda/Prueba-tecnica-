ALTER TABLE banking.financial_operations
    ADD COLUMN correction_of_operation_id UUID REFERENCES banking.financial_operations(id);

CREATE UNIQUE INDEX uk_financial_operation_correction
    ON banking.financial_operations(correction_of_operation_id)
    WHERE correction_of_operation_id IS NOT NULL;
