package com.trinity.bankingcore.transaction.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record FinancialOperation(
        UUID id,
        OperationType type,
        UUID sourceAccountId,
        UUID destinationAccountId,
        BigDecimal amount,
        String status,
        String idempotencyKey,
        String idempotencyHash,
        UUID correctionOfOperationId,
        UUID replacementForOperationId,
        String correctionReason,
        String initiatedBy,
        LocalDateTime occurredAt,
        List<FinancialMovement> movements) {

    public FinancialOperation(
            UUID id,
            OperationType type,
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            String status,
            String idempotencyKey,
            String idempotencyHash,
            UUID correctionOfOperationId,
            UUID replacementForOperationId,
            String correctionReason,
            LocalDateTime occurredAt,
            List<FinancialMovement> movements) {
        this(id, type, sourceAccountId, destinationAccountId, amount, status, idempotencyKey,
                idempotencyHash, correctionOfOperationId, replacementForOperationId,
                correctionReason, "legacy", occurredAt, movements);
    }

    public FinancialOperation(
            UUID id,
            OperationType type,
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            String status,
            String idempotencyKey,
            String idempotencyHash,
            UUID correctionOfOperationId,
            LocalDateTime occurredAt,
            List<FinancialMovement> movements) {
        this(id, type, sourceAccountId, destinationAccountId, amount, status, idempotencyKey,
                idempotencyHash, correctionOfOperationId, null, null, "legacy", occurredAt, movements);
    }
}
