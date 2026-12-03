package com.trinity.bankingcore.transaction.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

public record TransactionCommand(
        UUID sourceAccountId,
        UUID destinationAccountId,
        BigDecimal amount,
        String idempotencyKey,
        String initiatedBy) {

    public TransactionCommand(
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            String idempotencyKey) {
        this(sourceAccountId, destinationAccountId, amount, idempotencyKey, "legacy");
    }
}
