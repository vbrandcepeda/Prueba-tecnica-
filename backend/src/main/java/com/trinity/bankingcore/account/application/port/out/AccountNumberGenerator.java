package com.trinity.bankingcore.account.application.port.out;

import com.trinity.bankingcore.account.domain.AccountType;

public interface AccountNumberGenerator {

    String next(AccountType type);
}
