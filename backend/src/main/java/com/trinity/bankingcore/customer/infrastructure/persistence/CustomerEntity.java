package com.trinity.bankingcore.customer.infrastructure.persistence;

import com.trinity.bankingcore.customer.domain.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "customers", schema = "banking")
class CustomerEntity {

    @Id
    private UUID id;

    @Column(name = "identification_type", nullable = false, length = 50)
    private String identificationType;

    @Column(name = "identification_number", nullable = false, length = 50)
    private String identificationNumber;

    @Column(name = "first_names", nullable = false, length = 100)
    private String firstNames;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(length = 254)
    private String email;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected CustomerEntity() {
    }

    static CustomerEntity from(Customer customer) {
        CustomerEntity entity = new CustomerEntity();
        entity.id = customer.getId();
        entity.identificationType = customer.getIdentificationType();
        entity.identificationNumber = customer.getIdentificationNumber();
        entity.firstNames = customer.getFirstNames();
        entity.lastName = customer.getLastName();
        entity.email = customer.getEmail();
        entity.birthDate = customer.getBirthDate();
        entity.createdAt = customer.getCreatedAt();
        entity.updatedAt = customer.getUpdatedAt();
        return entity;
    }

    Customer toDomain() {
        return Customer.reconstitute(
                id,
                identificationType,
                identificationNumber,
                firstNames,
                lastName,
                email,
                birthDate,
                createdAt,
                updatedAt);
    }

    @PrePersist
    void initializeAuditDates() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void updateAuditDate() {
        updatedAt = LocalDateTime.now();
    }
}
