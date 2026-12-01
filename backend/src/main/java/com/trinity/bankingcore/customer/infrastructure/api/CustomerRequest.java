package com.trinity.bankingcore.customer.infrastructure.api;

import com.trinity.bankingcore.customer.application.port.in.CustomerCommand;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CustomerRequest(
        @NotBlank @Size(max = 50) String identificationType,
        @NotBlank @Size(max = 50) String identificationNumber,
        @NotBlank @Size(min = 2, max = 100) String firstNames,
        @NotBlank @Size(min = 2, max = 100) String lastName,
        @Email @Size(max = 254) String email,
        @NotNull @PastOrPresent LocalDate birthDate) {

    public CustomerCommand toCommand() {
        return new CustomerCommand(
                identificationType, identificationNumber, firstNames, lastName, email, birthDate);
    }
}
