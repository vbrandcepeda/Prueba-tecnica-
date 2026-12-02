package com.trinity.bankingcore.customer.domain;

import java.util.UUID;

public class CustomerHasAccountsException extends RuntimeException {

    public CustomerHasAccountsException(UUID customerId) {
        super("Customer " + customerId + " has linked financial accounts");
    }
}
