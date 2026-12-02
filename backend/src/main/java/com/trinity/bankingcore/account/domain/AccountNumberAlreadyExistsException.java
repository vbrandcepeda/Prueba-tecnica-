package com.trinity.bankingcore.account.domain;

public class AccountNumberAlreadyExistsException extends RuntimeException {

    public AccountNumberAlreadyExistsException() {
        super("Generated account number already exists");
    }
}
