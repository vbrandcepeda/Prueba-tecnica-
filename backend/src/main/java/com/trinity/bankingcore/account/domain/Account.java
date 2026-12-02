package com.trinity.bankingcore.account.domain;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

/** Business account. Balance changes are exposed only to the transaction use case. */
public class Account {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final UUID id;
    private final UUID customerId;
    private final String number;
    private final AccountType type;
    private AccountStatus status;
    private BigDecimal balance;
    private BigDecimal availableBalance;
    private boolean gmfExempt;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Account(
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
        this.id = id;
        this.customerId = customerId;
        this.number = number;
        this.type = type;
        this.status = status;
        this.balance = balance;
        this.availableBalance = availableBalance;
        this.gmfExempt = gmfExempt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Account create(UUID customerId, AccountType type, String number, boolean gmfExempt, Clock clock) {
        if (customerId == null) {
            throw new AccountValidationException("customerId", "must not be null");
        }
        if (type == null) {
            throw new AccountValidationException("type", "must not be null");
        }
        validateNumber(type, number);
        LocalDateTime now = LocalDateTime.now(clock);
        return new Account(
                UUID.randomUUID(), customerId, number, type, AccountStatus.ACTIVE, ZERO, ZERO, gmfExempt, now, now);
    }

    public static Account reconstitute(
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
        return new Account(id, customerId, number, type, status, balance, availableBalance, gmfExempt, createdAt, updatedAt);
    }

    public void updateGmfExempt(boolean value, Clock clock) {
        gmfExempt = value;
        updatedAt = LocalDateTime.now(clock);
    }

    public void activate(Clock clock) {
        if (status != AccountStatus.INACTIVE) {
            throw new AccountStateException("Only inactive accounts can be activated");
        }
        status = AccountStatus.ACTIVE;
        updatedAt = LocalDateTime.now(clock);
    }

    public void inactivate(Clock clock) {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountStateException("Only active accounts can be inactivated");
        }
        status = AccountStatus.INACTIVE;
        updatedAt = LocalDateTime.now(clock);
    }

    public void cancel(Clock clock) {
        if (status == AccountStatus.CANCELLED) {
            throw new AccountStateException("Cancelled accounts cannot be cancelled again");
        }
        if (balance.compareTo(BigDecimal.ZERO) != 0) {
            throw new AccountStateException("An account can only be cancelled with zero balance");
        }
        status = AccountStatus.CANCELLED;
        updatedAt = LocalDateTime.now(clock);
    }

    public void credit(BigDecimal amount, Clock clock) {
        validateActive();
        BigDecimal normalized = validateAmount(amount);
        setBalances(getBalance().add(normalized), getAvailableBalance().add(normalized), clock);
    }

    public void debit(BigDecimal amount, Clock clock) {
        validateActive();
        BigDecimal normalized = validateAmount(amount);
        BigDecimal nextBalance = getBalance().subtract(normalized);
        BigDecimal nextAvailable = getAvailableBalance().subtract(normalized);
        if (type == AccountType.SAVINGS && nextBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new AccountStateException("Savings accounts cannot have a negative balance");
        }
        if (nextAvailable.compareTo(BigDecimal.ZERO) < 0) {
            throw new AccountStateException("Insufficient available balance");
        }
        setBalances(nextBalance, nextAvailable, clock);
    }

    private void validateActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountStateException("Only active accounts can execute financial transactions");
        }
    }

    private static BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new AccountValidationException("amount", "must not be null");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new AccountValidationException("amount", "must be greater than zero");
        }
        if (amount.scale() > 2) {
            throw new AccountValidationException("amount", "must have at most 2 decimal places");
        }
        return amount.setScale(2);
    }

    private void setBalances(BigDecimal balance, BigDecimal availableBalance, Clock clock) {
        this.balance = balance.setScale(2);
        this.availableBalance = availableBalance.setScale(2);
        updatedAt = LocalDateTime.now(clock);
    }

    private static void validateNumber(AccountType type, String number) {
        if (number == null || !number.matches("\\d{10}")) {
            throw new AccountValidationException("number", "must contain exactly 10 digits");
        }
        if (!number.startsWith(type.prefix())) {
            throw new AccountValidationException("number", "does not match the account type prefix");
        }
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public String getNumber() { return number; }
    public AccountType getType() { return type; }
    public AccountStatus getStatus() { return status; }
    public BigDecimal getBalance() { return balance; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public boolean isGmfExempt() { return gmfExempt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
