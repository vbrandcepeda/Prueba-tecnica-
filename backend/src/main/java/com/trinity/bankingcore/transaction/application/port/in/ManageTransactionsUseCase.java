package com.trinity.bankingcore.transaction.application.port.in;

import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import com.trinity.bankingcore.transaction.domain.AccountStatement;
import com.trinity.bankingcore.transaction.domain.TransactionCorrection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ManageTransactionsUseCase {
    FinancialOperation deposit(TransactionCommand command);
    FinancialOperation withdraw(TransactionCommand command);
    FinancialOperation transfer(TransactionCommand command);
    FinancialOperation get(UUID operationId);
    List<FinancialOperation> list();
    List<FinancialMovement> movementsByAccount(UUID accountId);
    AccountStatement statement(UUID accountId);
    AccountStatement statement(UUID accountId, LocalDateTime from, LocalDateTime to);
    FinancialOperation reverse(UUID operationId, String idempotencyKey, String reason, String initiatedBy);
    TransactionCorrection correct(UUID operationId, CorrectTransactionCommand command, String initiatedBy);
}
