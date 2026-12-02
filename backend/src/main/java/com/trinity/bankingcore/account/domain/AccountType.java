package com.trinity.bankingcore.account.domain;

public enum AccountType {
    SAVINGS("53"),
    CHECKING("33");

    private final String prefix;

    AccountType(String prefix) {
        this.prefix = prefix;
    }

    public String prefix() {
        return prefix;
    }
}
