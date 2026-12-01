package com.trinity.bankingcore.customer.domain;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Pattern;

public class Customer {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UUID id;
    private String identificationType;
    private String identificationNumber;
    private String firstNames;
    private String lastName;
    private String email;
    private LocalDate birthDate;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Customer(
            UUID id,
            String identificationType,
            String identificationNumber,
            String firstNames,
            String lastName,
            String email,
            LocalDate birthDate,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.id = id;
        this.identificationType = identificationType;
        this.identificationNumber = identificationNumber;
        this.firstNames = firstNames;
        this.lastName = lastName;
        this.email = email;
        this.birthDate = birthDate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Customer create(
            String identificationType,
            String identificationNumber,
            String firstNames,
            String lastName,
            String email,
            LocalDate birthDate,
            Clock clock) {
        String normalizedType = required("identificationType", identificationType);
        String normalizedNumber = required("identificationNumber", identificationNumber);
        String normalizedFirstNames = requiredName("firstNames", firstNames);
        String normalizedLastName = requiredName("lastName", lastName);
        String normalizedEmail = normalizeEmail(email);
        validateBirthDate(birthDate, clock);

        LocalDateTime now = LocalDateTime.now(clock);
        return new Customer(
                UUID.randomUUID(),
                normalizedType,
                normalizedNumber,
                normalizedFirstNames,
                normalizedLastName,
                normalizedEmail,
                birthDate,
                now,
                now);
    }

    public static Customer reconstitute(
            UUID id,
            String identificationType,
            String identificationNumber,
            String firstNames,
            String lastName,
            String email,
            LocalDate birthDate,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        return new Customer(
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

    public void update(
            String identificationType,
            String identificationNumber,
            String firstNames,
            String lastName,
            String email,
            LocalDate birthDate,
            Clock clock) {
        String normalizedType = required("identificationType", identificationType);
        String normalizedNumber = required("identificationNumber", identificationNumber);
        String normalizedFirstNames = requiredName("firstNames", firstNames);
        String normalizedLastName = requiredName("lastName", lastName);
        String normalizedEmail = normalizeEmail(email);
        validateBirthDate(birthDate, clock);

        this.identificationType = normalizedType;
        this.identificationNumber = normalizedNumber;
        this.firstNames = normalizedFirstNames;
        this.lastName = normalizedLastName;
        this.email = normalizedEmail;
        this.birthDate = birthDate;
        updatedAt = LocalDateTime.now(clock);
    }

    private static String required(String field, String value) {
        if (value == null || value.isBlank()) {
            throw new CustomerValidationException(field, "must not be blank");
        }
        String normalized = value.trim();
        if (normalized.length() > 50) {
            throw new CustomerValidationException(field, "must be at most 50 characters");
        }
        return normalized;
    }

    private static String requiredName(String field, String value) {
        if (value == null || value.trim().length() < 2) {
            throw new CustomerValidationException(field, "must be at least 2 characters");
        }
        String normalized = value.trim();
        if (normalized.length() > 100) {
            throw new CustomerValidationException(field, "must be at most 100 characters");
        }
        return normalized;
    }

    private static String normalizeEmail(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > 254 || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new CustomerValidationException("email", "must be a well-formed email address");
        }
        return normalized;
    }

    private static void validateBirthDate(LocalDate birthDate, Clock clock) {
        if (birthDate == null) {
            throw new CustomerValidationException("birthDate", "must not be null");
        }
        if (birthDate.isAfter(LocalDate.now(clock).minusYears(18))) {
            throw new CustomerValidationException("birthDate", "customer must be at least 18 years old");
        }
    }

    public UUID getId() {
        return id;
    }

    public String getIdentificationType() {
        return identificationType;
    }

    public String getIdentificationNumber() {
        return identificationNumber;
    }

    public String getFirstNames() {
        return firstNames;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
