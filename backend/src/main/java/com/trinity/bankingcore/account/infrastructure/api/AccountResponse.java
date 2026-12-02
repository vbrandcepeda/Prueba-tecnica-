package com.trinity.bankingcore.account.infrastructure.api;

import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountStatus;
import com.trinity.bankingcore.account.domain.AccountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        UUID customerId,
        String number,
        AccountType type,
        AccountStatus status,
        BigDecimal balance,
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
