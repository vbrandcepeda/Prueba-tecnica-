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
        LocalDateTime occurredAt,
        List<FinancialMovement> movements) {
}
