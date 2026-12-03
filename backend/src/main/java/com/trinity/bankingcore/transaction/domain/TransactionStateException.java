package com.trinity.bankingcore.transaction.domain;

public class TransactionStateException extends RuntimeException {
    public TransactionStateException(String message) {
        super(message);
    }
}
