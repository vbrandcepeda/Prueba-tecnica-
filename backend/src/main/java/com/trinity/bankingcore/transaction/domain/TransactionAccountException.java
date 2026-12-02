package com.trinity.bankingcore.transaction.domain;

import java.util.UUID;

public class TransactionAccountException extends RuntimeException {
    public TransactionAccountException(UUID id) {
        super("Account %s is not available for the transaction".formatted(id));
    }
}
