package com.trinity.bankingcore.transaction.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record AccountStatement(
        UUID accountId,
        BigDecimal openingBalance,
        BigDecimal closingBalance,
        LocalDateTime generatedAt,
        List<FinancialMovement> movements) {
}
