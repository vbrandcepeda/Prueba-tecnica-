package com.trinity.bankingcore.customer.domain;

import java.util.UUID;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(UUID id) {
        super("Customer %s was not found.".formatted(id));
    }
}
