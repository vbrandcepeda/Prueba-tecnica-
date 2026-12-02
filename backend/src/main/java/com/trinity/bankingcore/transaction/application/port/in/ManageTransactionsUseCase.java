package com.trinity.bankingcore.transaction.application.port.in;

import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import com.trinity.bankingcore.transaction.domain.AccountStatement;
import java.util.List;
import java.util.UUID;

public interface ManageTransactionsUseCase {
    FinancialOperation deposit(TransactionCommand command);
    FinancialOperation withdraw(TransactionCommand command);
    FinancialOperation transfer(TransactionCommand command);
    List<FinancialOperation> list();
    List<FinancialMovement> movementsByAccount(UUID accountId);
    AccountStatement statement(UUID accountId);
}
