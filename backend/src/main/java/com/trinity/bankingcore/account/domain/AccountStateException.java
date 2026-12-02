package com.trinity.bankingcore.account.domain;

public class AccountStateException extends RuntimeException {

    public AccountStateException(String message) {
        super(message);
    }
}
