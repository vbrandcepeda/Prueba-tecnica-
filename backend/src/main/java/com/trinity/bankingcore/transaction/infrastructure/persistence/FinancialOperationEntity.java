package com.trinity.bankingcore.transaction.infrastructure.persistence;

import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import com.trinity.bankingcore.transaction.domain.OperationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "financial_operations", schema = "banking")
class FinancialOperationEntity {

    @Id private UUID id;
    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false)
    private OperationType type;
    @Column(name = "source_account_id")
    private UUID sourceAccountId;
    @Column(name = "destination_account_id")
    private UUID destinationAccountId;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private String status;
    @Column(name = "idempotency_key")
    private String idempotencyKey;
    @Column(name = "idempotency_hash")
    private String idempotencyHash;
    @Column(name = "correction_of_operation_id")
    private UUID correctionOfOperationId;
    @Column(name = "replacement_for_operation_id")
    private UUID replacementForOperationId;
    @Column(name = "correction_reason", length = 500)
    private String correctionReason;
    @Column(name = "initiated_by", nullable = false, length = 100)
    private String initiatedBy;
    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    protected FinancialOperationEntity() {}

    UUID getId() {
        return id;
    }

    static FinancialOperationEntity from(FinancialOperation operation) {
        FinancialOperationEntity entity = new FinancialOperationEntity();
        entity.id = operation.id();
        entity.type = operation.type();
        entity.sourceAccountId = operation.sourceAccountId();
        entity.destinationAccountId = operation.destinationAccountId();
        entity.amount = operation.amount();
        entity.status = operation.status();
        entity.idempotencyKey = operation.idempotencyKey();
        entity.idempotencyHash = operation.idempotencyHash();
        entity.correctionOfOperationId = operation.correctionOfOperationId();
        entity.replacementForOperationId = operation.replacementForOperationId();
        entity.correctionReason = operation.correctionReason();
        entity.initiatedBy = operation.initiatedBy();
        entity.occurredAt = operation.occurredAt();
        return entity;
    }

    FinancialOperation toDomain(List<com.trinity.bankingcore.transaction.domain.FinancialMovement> movements) {
        return new FinancialOperation(
                id, type, sourceAccountId, destinationAccountId, amount, status,
                idempotencyKey, idempotencyHash, correctionOfOperationId,
                replacementForOperationId, correctionReason, initiatedBy, occurredAt, movements);
    }
}
