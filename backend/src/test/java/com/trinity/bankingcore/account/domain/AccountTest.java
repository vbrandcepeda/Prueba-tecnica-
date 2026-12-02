package com.trinity.bankingcore.account.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void createsSavingsAccountActiveWithZeroMonetaryBalances() {
        Account account = Account.create(UUID.randomUUID(), AccountType.SAVINGS, "5300000001", true, CLOCK);

        assertEquals(AccountStatus.ACTIVE, account.getStatus());
        assertEquals(new BigDecimal("0.00"), account.getBalance());
        assertEquals(new BigDecimal("0.00"), account.getAvailableBalance());
    }

    @Test
    void rejectsNumberThatDoesNotMatchTheAccountTypePrefix() {
        assertThrows(
                AccountValidationException.class,
                () -> Account.create(UUID.randomUUID(), AccountType.CHECKING, "5300000001", false, CLOCK));
    }

    @Test
    void supportsOnlyValidStateTransitionsAndZeroBalanceCancellation() {
        Account account = Account.create(UUID.randomUUID(), AccountType.SAVINGS, "5300000001", false, CLOCK);
        account.inactivate(CLOCK);
        account.activate(CLOCK);
        account.cancel(CLOCK);

        assertEquals(AccountStatus.CANCELLED, account.getStatus());
        assertThrows(AccountStateException.class, () -> account.activate(CLOCK));

        Account withBalance = Account.reconstitute(
                UUID.randomUUID(), UUID.randomUUID(), "5300000002", AccountType.SAVINGS, AccountStatus.ACTIVE,
                new BigDecimal("1.00"), new BigDecimal("1.00"), false,
                java.time.LocalDateTime.now(CLOCK), java.time.LocalDateTime.now(CLOCK));
        assertThrows(AccountStateException.class, () -> withBalance.cancel(CLOCK));
    }
}
