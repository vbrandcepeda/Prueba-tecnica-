package com.trinity.bankingcore.transaction.domain;

public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException() {
        super("The idempotency key is already used by a different financial operation.");
    }
}
