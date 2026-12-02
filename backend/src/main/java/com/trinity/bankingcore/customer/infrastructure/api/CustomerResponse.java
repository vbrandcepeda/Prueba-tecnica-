package com.trinity.bankingcore.customer.infrastructure.api;

import com.trinity.bankingcore.customer.domain.Customer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String identificationType,
        String identificationNumber,
        String firstNames,
        String lastName,
        String email,
        LocalDate birthDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getIdentificationType(),
                customer.getIdentificationNumber(),
                customer.getFirstNames(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getBirthDate(),
                customer.getCreatedAt(),
                customer.getUpdatedAt());
    }
}
