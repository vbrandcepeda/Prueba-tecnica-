package com.trinity.bankingcore.customer.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class CustomerTest {

    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void createsAdultCustomerAndNormalizesOptionalEmail() {
        Customer customer = Customer.create(
                " CC ", " 123 ", " Ana Maria ", " Lopez ", " ", LocalDate.of(2008, 12, 1), CLOCK);

        assertEquals("CC", customer.getIdentificationType());
        assertEquals("123", customer.getIdentificationNumber());
        assertEquals("Ana Maria", customer.getFirstNames());
        assertEquals("Lopez", customer.getLastName());
        assertNull(customer.getEmail());
        assertEquals(customer.getCreatedAt(), customer.getUpdatedAt());
        assertEquals(2008, customer.getBirthDate().getYear());
    }

    @Test
    void rejectsMinorAndInvalidEmail() {
        assertEquals(
                "birthDate",
                assertThrows(
                                CustomerValidationException.class,
                                () -> Customer.create(
                                        "CC",
                                        "123",
                                        "Ana Maria",
                                        "Lopez",
                                        null,
                                        LocalDate.of(2008, 12, 2),
                                        CLOCK))
                        .getField());

        assertEquals(
                "email",
                assertThrows(
                                CustomerValidationException.class,
                                () -> Customer.create(
                                        "CC",
                                        "123",
                                        "Ana Maria",
                                        "Lopez",
                                        "not-an-email",
                                        LocalDate.of(1990, 1, 1),
                                        CLOCK))
                        .getField());
    }

    @Test
    void updatesCustomerFieldsAndModificationDate() {
        Customer customer = customer();
        Clock later = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

        customer.update("PP", "456", "Beatriz", "Perez", "b@example.com", LocalDate.of(1995, 1, 1), later);

        assertEquals("PP", customer.getIdentificationType());
        assertEquals("456", customer.getIdentificationNumber());
        assertEquals("Beatriz", customer.getFirstNames());
        assertEquals("Perez", customer.getLastName());
        assertEquals("b@example.com", customer.getEmail());
        assertEquals(LocalDate.of(1995, 1, 1), customer.getBirthDate());
        assertNotNull(customer.getCreatedAt());
        assertEquals(LocalDate.of(2026, 12, 2), customer.getUpdatedAt().toLocalDate());
    }

    @Test
    void rejectsNamesShorterThanTwoCharactersOnUpdate() {
        Customer customer = customer();

        CustomerValidationException exception = assertThrows(
                CustomerValidationException.class,
                () -> customer.update("CC", "123", "A", "Lopez", null, LocalDate.of(1990, 1, 1), CLOCK));

        assertEquals("firstNames", exception.getField());
    }

    @Test
    void rejectsMinorOnUpdateWithoutPartiallyChangingCustomer() {
        Customer customer = customer();

        assertThrows(
                CustomerValidationException.class,
                () -> customer.update("PP", "456", "Beatriz", "Perez", null, LocalDate.of(2010, 1, 1), CLOCK));

        assertEquals("CC", customer.getIdentificationType());
        assertEquals("123", customer.getIdentificationNumber());
        assertEquals("Ana Maria", customer.getFirstNames());
    }

    private Customer customer() {
        return Customer.create(
                "CC", "123", "Ana Maria", "Lopez", null, LocalDate.of(1990, 1, 1), CLOCK);
    }
}
