package com.trinity.bankingcore.account.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

interface SpringDataAccountRepository extends JpaRepository<AccountEntity, UUID> {

    List<AccountEntity> findAllByOrderByCreatedAtAsc();

    List<AccountEntity> findByCustomerIdOrderByCreatedAtAsc(UUID customerId);

    boolean existsByNumber(String number);

    boolean existsByCustomerId(UUID customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from AccountEntity account where account.id = :id")
    java.util.Optional<AccountEntity> findByIdForUpdate(@Param("id") UUID id);
}
