package com.trinity.bankingcore.transaction.domain;

import java.util.UUID;

public record TransactionCorrection(
        UUID originalOperationId,
        String reason,
        FinancialOperation compensation,
        FinancialOperation replacement) {
}
