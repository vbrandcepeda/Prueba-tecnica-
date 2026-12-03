package com.trinity.bankingcore.account.infrastructure.persistence;

import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountStatus;
import com.trinity.bankingcore.account.domain.AccountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "accounts", schema = "banking")
class AccountEntity {

    @Id
    private UUID id;
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;
    @Column(name = "account_number", nullable = false, unique = true, length = 10)
    private String number;
    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 10)
    private AccountType type;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AccountStatus status;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;
    @Column(name = "available_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal availableBalance;
    @Column(name = "gmf_exempt", nullable = false)
    private boolean gmfExempt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected AccountEntity() {
    }

    static AccountEntity from(Account account) {
        AccountEntity entity = new AccountEntity();
        entity.id = account.getId();
        entity.customerId = account.getCustomerId();
        entity.number = account.getNumber();
        entity.type = account.getType();
        entity.status = account.getStatus();
        entity.balance = account.getBalance();
        entity.availableBalance = account.getAvailableBalance();
        entity.gmfExempt = account.isGmfExempt();
        entity.createdAt = account.getCreatedAt();
        entity.updatedAt = account.getUpdatedAt();
        return entity;
    }

    Account toDomain() {
        return Account.reconstitute(
                id, customerId, number, type, status, balance, availableBalance, gmfExempt, createdAt, updatedAt);
    }

    void applyDomainBalance(Account account) {
        balance = account.getBalance();
        availableBalance = account.getAvailableBalance();
        status = account.getStatus();
        gmfExempt = account.isGmfExempt();
        updatedAt = account.getUpdatedAt();
    }

    void applyAdministrativeChange(Account account) {
        status = account.getStatus();
        gmfExempt = account.isGmfExempt();
        updatedAt = account.getUpdatedAt();
    }

    void applyBalanceChange(Account account) {
        balance = account.getBalance();
        availableBalance = account.getAvailableBalance();
        status = account.getStatus();
        updatedAt = account.getUpdatedAt();
    }
}
