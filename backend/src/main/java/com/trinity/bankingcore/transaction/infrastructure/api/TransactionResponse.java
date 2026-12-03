package com.trinity.bankingcore.transaction.infrastructure.api;

import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonFormat;

public record TransactionResponse(
        UUID id,
        String type,
        UUID sourceAccountId,
        UUID destinationAccountId,
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        BigDecimal amount,
        String status,
        LocalDateTime occurredAt,
        UUID correctionOfOperationId,
        UUID replacementForOperationId,
        String correctionReason,
        String initiatedBy,
        List<MovementResponse> movements) {

    public static TransactionResponse from(FinancialOperation operation) {
        return new TransactionResponse(
                operation.id(),
                operation.type().name(),
                operation.sourceAccountId(),
                operation.destinationAccountId(),
                operation.amount(),
                operation.status(),
                operation.occurredAt(),
                operation.correctionOfOperationId(),
                operation.replacementForOperationId(),
                operation.correctionReason(),
                operation.initiatedBy(),
                operation.movements().stream().map(MovementResponse::from).toList());
    }

    public record MovementResponse(
            UUID id,
            UUID accountId,
            String type,
            @JsonFormat(shape = JsonFormat.Shape.STRING)
            BigDecimal amount,
            @JsonFormat(shape = JsonFormat.Shape.STRING)
            BigDecimal balanceAfter,
            LocalDateTime occurredAt) {
        public static MovementResponse from(FinancialMovement movement) {
            return new MovementResponse(
                    movement.id(), movement.accountId(), movement.type().name(),
                    movement.amount(), movement.balanceAfter(), movement.occurredAt());
        }
    }
}
