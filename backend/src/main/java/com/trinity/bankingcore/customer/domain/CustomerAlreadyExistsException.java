package com.trinity.bankingcore.customer.domain;

public class CustomerAlreadyExistsException extends RuntimeException {

    public CustomerAlreadyExistsException() {
        super("A customer with this identification already exists.");
    }
}
