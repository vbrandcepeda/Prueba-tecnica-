package com.trinity.bankingcore.customer.application.port.in;

import java.time.LocalDate;

public record CustomerCommand(
        String identificationType,
        String identificationNumber,
        String firstNames,
        String lastName,
        String email,
        LocalDate birthDate) {
}
