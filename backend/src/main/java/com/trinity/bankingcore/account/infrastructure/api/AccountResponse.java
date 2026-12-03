package com.trinity.bankingcore.account.infrastructure.api;

import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountStatus;
import com.trinity.bankingcore.account.domain.AccountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonFormat;

public record AccountResponse(
        UUID id,
        UUID customerId,
        String number,
        AccountType type,
        AccountStatus status,
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        BigDecimal balance,
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        BigDecimal availableBalance,
        boolean gmfExempt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getCustomerId(),
                account.getNumber(),
                account.getType(),
                account.getStatus(),
                account.getBalance(),
                account.getAvailableBalance(),
                account.isGmfExempt(),
                account.getCreatedAt(),
                account.getUpdatedAt());
    }
}
