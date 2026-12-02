package com.trinity.bankingcore.transaction.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record FinancialMovement(
        UUID id,
        UUID operationId,
        UUID accountId,
        MovementType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        LocalDateTime occurredAt) {
}
