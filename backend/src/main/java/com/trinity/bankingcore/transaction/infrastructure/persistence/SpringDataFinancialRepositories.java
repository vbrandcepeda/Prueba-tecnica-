package com.trinity.bankingcore.transaction.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataFinancialOperationRepository extends JpaRepository<FinancialOperationEntity, UUID> {
    Optional<FinancialOperationEntity> findByIdempotencyKey(String idempotencyKey);
    Optional<FinancialOperationEntity> findByReplacementForOperationId(UUID originalOperationId);
    List<FinancialOperationEntity> findAllByOrderByOccurredAtDesc();
    boolean existsByCorrectionOfOperationId(UUID originalOperationId);
    boolean existsByReplacementForOperationId(UUID originalOperationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select operation from FinancialOperationEntity operation where operation.id = :operationId")
    Optional<FinancialOperationEntity> findByIdForUpdate(@Param("operationId") UUID operationId);
}

interface SpringDataFinancialMovementRepository extends JpaRepository<FinancialMovementEntity, UUID> {
    List<FinancialMovementEntity> findByAccountIdOrderByOccurredAtDesc(UUID accountId);
    List<FinancialMovementEntity> findByOperationIdOrderByOccurredAtAsc(UUID operationId);
}
