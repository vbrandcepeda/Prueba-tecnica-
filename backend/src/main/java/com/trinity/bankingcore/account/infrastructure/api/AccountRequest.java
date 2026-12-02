package com.trinity.bankingcore.account.infrastructure.api;

import com.trinity.bankingcore.account.application.port.in.AccountCommand;
import com.trinity.bankingcore.account.domain.AccountType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AccountRequest(@NotNull UUID customerId, @NotNull AccountType type, boolean gmfExempt) {

    public AccountCommand toCommand() {
        return new AccountCommand(customerId, type, gmfExempt);
    }
}
