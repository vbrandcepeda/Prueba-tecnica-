package com.trinity.bankingcore.transaction.infrastructure.api;

import com.trinity.bankingcore.transaction.application.port.in.TransactionCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record TransactionRequest(
        UUID accountId,
        UUID sourceAccountId,
        UUID destinationAccountId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @Size(max = 100) String idempotencyKey) {

    TransactionCommand toCommand(String initiatedBy) {
        UUID source = accountId != null ? accountId : sourceAccountId;
        return new TransactionCommand(source, destinationAccountId, amount, idempotencyKey, initiatedBy);
    }
}
