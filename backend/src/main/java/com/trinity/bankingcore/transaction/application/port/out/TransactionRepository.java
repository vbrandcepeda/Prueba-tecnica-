package com.trinity.bankingcore.transaction.application.port.out;

import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository {
    Optional<FinancialOperation> findById(UUID id);
    Optional<FinancialOperation> findByIdForUpdate(UUID id);
    boolean existsCorrectionOf(UUID originalOperationId);
    boolean existsReplacementFor(UUID originalOperationId);
    void acquireIdempotencyLock(String idempotencyKey);
    Optional<FinancialOperation> findByIdempotencyKey(String idempotencyKey);
    Optional<FinancialOperation> findReplacementFor(UUID originalOperationId);
    FinancialOperation save(FinancialOperation operation, List<FinancialMovement> movements);
    List<FinancialOperation> findAll();
    List<FinancialMovement> findMovementsByAccount(UUID accountId);
}
