package com.trinity.bankingcore.account.application.port.in;

import com.trinity.bankingcore.account.domain.AccountType;
import java.util.UUID;

public record AccountCommand(UUID customerId, AccountType type, boolean gmfExempt) {
}
