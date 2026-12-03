package com.trinity.bankingcore.transaction.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataFinancialOperationRepository extends JpaRepository<FinancialOperationEntity, UUID> {
    Optional<FinancialOperationEntity> findByIdempotencyKey(String idempotencyKey);
    Optional<FinancialOperationEntity> findByReplacementForOperationId(UUID originalOperationId);
    List<FinancialOperationEntity> findAllByOrderByOccurredAtDesc();
    boolean existsByCorrectionOfOperationId(UUID originalOperationId);
    boolean existsByReplacementForOperationId(UUID originalOperationId);

}

interface SpringDataFinancialMovementRepository extends JpaRepository<FinancialMovementEntity, UUID> {
    List<FinancialMovementEntity> findByAccountIdOrderByOccurredAtDesc(UUID accountId);
    List<FinancialMovementEntity> findByOperationIdOrderByOccurredAtAsc(UUID operationId);
}
