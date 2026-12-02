package com.trinity.bankingcore.account.infrastructure.number;

import com.trinity.bankingcore.account.application.port.out.AccountNumberGenerator;
import com.trinity.bankingcore.account.domain.AccountType;
import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
class SecureAccountNumberGenerator implements AccountNumberGenerator {

    private final SecureRandom random = new SecureRandom();

    @Override
    public String next(AccountType type) {
        return type.prefix() + String.format("%08d", random.nextInt(100_000_000));
    }
}
