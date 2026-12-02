package com.trinity.bankingcore.customer.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataCustomerRepository extends JpaRepository<CustomerEntity, UUID> {

    Optional<CustomerEntity> findByIdentificationTypeAndIdentificationNumber(
            String identificationType, String identificationNumber);

    boolean existsByIdentificationTypeAndIdentificationNumberAndIdNot(
            String identificationType, String identificationNumber, UUID id);

    boolean existsByIdentificationTypeAndIdentificationNumber(
            String identificationType, String identificationNumber);

    List<CustomerEntity> findAllByOrderByCreatedAtAsc();
}
