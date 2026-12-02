package com.trinity.bankingcore.transaction.infrastructure.persistence;

import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.MovementType;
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
@Table(name = "financial_movements", schema = "banking")
class FinancialMovementEntity {

    @Id private UUID id;
    @Column(name = "operation_id", nullable = false)
    private UUID operationId;
    @Column(name = "account_id", nullable = false)
    private UUID accountId;
    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false)
    private MovementType type;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(name = "balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;
    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    protected FinancialMovementEntity() {}

    static FinancialMovementEntity from(FinancialMovement movement) {
        FinancialMovementEntity entity = new FinancialMovementEntity();
        entity.id = movement.id();
        entity.operationId = movement.operationId();
        entity.accountId = movement.accountId();
        entity.type = movement.type();
        entity.amount = movement.amount();
        entity.balanceAfter = movement.balanceAfter();
        entity.occurredAt = movement.occurredAt();
        return entity;
    }

    FinancialMovement toDomain() {
        return new FinancialMovement(id, operationId, accountId, type, amount, balanceAfter, occurredAt);
    }
}
