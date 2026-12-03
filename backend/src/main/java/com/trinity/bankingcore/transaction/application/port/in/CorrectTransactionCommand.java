package com.trinity.bankingcore.transaction.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

public record CorrectTransactionCommand(
        UUID sourceAccountId,
        UUID destinationAccountId,
        BigDecimal amount,
        String reason,
        String idempotencyKey) {
}
