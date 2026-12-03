package com.trinity.bankingcore.transaction.domain;

import java.util.UUID;

public class TransactionNotFoundException extends RuntimeException {
    public TransactionNotFoundException(UUID operationId) {
        super("Financial operation was not found: " + operationId);
    }
}
