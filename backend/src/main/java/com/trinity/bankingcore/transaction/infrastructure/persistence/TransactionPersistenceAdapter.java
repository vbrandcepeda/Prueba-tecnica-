package com.trinity.bankingcore.transaction.infrastructure.persistence;

import com.trinity.bankingcore.transaction.application.port.out.TransactionRepository;
import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
class TransactionPersistenceAdapter implements TransactionRepository {

    private final SpringDataFinancialOperationRepository operations;
    private final SpringDataFinancialMovementRepository movements;
    private final EntityManager entityManager;

    TransactionPersistenceAdapter(
            SpringDataFinancialOperationRepository operations,
            SpringDataFinancialMovementRepository movements,
            EntityManager entityManager) {
        this.operations = operations;
        this.movements = movements;
        this.entityManager = entityManager;
    }

    @Override
    public void acquireIdempotencyLock(String idempotencyKey) {
        entityManager.createNativeQuery("select pg_advisory_xact_lock(hashtext(:key))")
                .setParameter("key", idempotencyKey)
                .getSingleResult();
    }

    @Override
    public Optional<FinancialOperation> findById(UUID id) {
        return operations.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<FinancialOperation> lockAndFindById(UUID id) {
        entityManager.createNativeQuery("select pg_advisory_xact_lock(hashtext(:key))")
                .setParameter("key", "operation:" + id)
                .getSingleResult();
        return operations.findById(id).map(this::toDomain);
    }

    @Override
    public boolean existsCorrectionOf(UUID originalOperationId) {
        return operations.existsByCorrectionOfOperationId(originalOperationId);
    }

    @Override
    public boolean existsReplacementFor(UUID originalOperationId) {
        return operations.existsByReplacementForOperationId(originalOperationId);
    }

    @Override
    public Optional<FinancialOperation> findByIdempotencyKey(String idempotencyKey) {
        return operations.findByIdempotencyKey(idempotencyKey).map(this::toDomain);
    }

    @Override
    public Optional<FinancialOperation> findReplacementFor(UUID originalOperationId) {
        return operations.findByReplacementForOperationId(originalOperationId).map(this::toDomain);
    }

    @Override
    public FinancialOperation save(FinancialOperation operation, List<FinancialMovement> movementList) {
        try {
            FinancialOperationEntity saved = FinancialOperationEntity.from(operation);
            entityManager.persist(saved);
            entityManager.flush();
            List<FinancialMovement> savedMovements = movementList.stream()
                    .map(movement -> {
                        FinancialMovementEntity entity = FinancialMovementEntity.from(movement);
                        entityManager.persist(entity);
                        entityManager.flush();
                        return entity.toDomain();
                    })
                    .toList();
            return saved.toDomain(savedMovements);
        } catch (DataIntegrityViolationException exception) {
            throw new com.trinity.bankingcore.transaction.domain.IdempotencyConflictException();
        }
    }

    @Override
    public List<FinancialOperation> findAll() {
        return operations.findAllByOrderByOccurredAtDesc().stream()
                .map(entity -> entity.toDomain(List.of()))
                .toList();
    }

    private FinancialOperation toDomain(FinancialOperationEntity entity) {
        return entity.toDomain(movements.findByOperationIdOrderByOccurredAtAsc(entity.getId()).stream()
                .map(FinancialMovementEntity::toDomain)
                .toList());
    }

    @Override
    public List<FinancialMovement> findMovementsByAccount(UUID accountId) {
        return movements.findByAccountIdOrderByOccurredAtDesc(accountId).stream()
                .map(FinancialMovementEntity::toDomain)
                .toList();
    }
}
