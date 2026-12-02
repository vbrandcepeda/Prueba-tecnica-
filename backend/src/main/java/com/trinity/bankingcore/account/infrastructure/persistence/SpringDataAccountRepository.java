package com.trinity.bankingcore.account.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataAccountRepository extends JpaRepository<AccountEntity, UUID> {

    List<AccountEntity> findByCustomerIdOrderByCreatedAtAsc(UUID customerId);

    boolean existsByNumber(String number);

    boolean existsByCustomerId(UUID customerId);
}
