package com.trinity.bankingcore.transaction.application;

import com.trinity.bankingcore.account.application.port.out.AccountRepository;
import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountNotFoundException;
import com.trinity.bankingcore.transaction.application.port.in.ManageTransactionsUseCase;
import com.trinity.bankingcore.transaction.application.port.in.TransactionCommand;
import com.trinity.bankingcore.transaction.application.port.out.TransactionRepository;
import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import com.trinity.bankingcore.transaction.domain.MovementType;
import com.trinity.bankingcore.transaction.domain.OperationType;
import com.trinity.bankingcore.transaction.domain.TransactionValidationException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TransactionService implements ManageTransactionsUseCase {

    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final Clock clock;

    @Autowired
    public TransactionService(AccountRepository accounts, TransactionRepository transactions) {
        this(accounts, transactions, Clock.systemDefaultZone());
    }

    public TransactionService(AccountRepository accounts, TransactionRepository transactions, Clock clock) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Override
    public FinancialOperation deposit(TransactionCommand command) {
        BigDecimal amount = validateAmount(command.amount());
        FinancialOperation existing = findIdempotent(command.idempotencyKey());
        if (existing != null) {
            return existing;
        }
        Account account = lockAccount(command.sourceAccountId());
        account.credit(amount, clock);
        accounts.save(account);
        LocalDateTime now = LocalDateTime.now(clock);
        UUID operationId = UUID.randomUUID();
        FinancialOperation operation = new FinancialOperation(
                operationId, OperationType.DEPOSIT, account.getId(), null, amount,
                "COMPLETED", normalizedKey(command.idempotencyKey()), now, List.of());
        FinancialMovement movement = new FinancialMovement(
                UUID.randomUUID(), operationId, account.getId(), MovementType.CREDIT,
                amount, account.getBalance(), now);
        return transactions.save(operation, List.of(movement));
    }

    @Override
    public FinancialOperation withdraw(TransactionCommand command) {
        BigDecimal amount = validateAmount(command.amount());
        FinancialOperation existing = findIdempotent(command.idempotencyKey());
        if (existing != null) {
            return existing;
        }
        Account account = lockAccount(command.sourceAccountId());
        account.debit(amount, clock);
        accounts.save(account);
        LocalDateTime now = LocalDateTime.now(clock);
        UUID operationId = UUID.randomUUID();
        FinancialOperation operation = new FinancialOperation(
                operationId, OperationType.WITHDRAWAL, account.getId(), null, amount,
                "COMPLETED", normalizedKey(command.idempotencyKey()), now, List.of());
        FinancialMovement movement = new FinancialMovement(
                UUID.randomUUID(), operationId, account.getId(), MovementType.DEBIT,
                amount, account.getBalance(), now);
        return transactions.save(operation, List.of(movement));
    }

    @Override
    public FinancialOperation transfer(TransactionCommand command) {
        BigDecimal amount = validateAmount(command.amount());
        if (command.sourceAccountId() == null || command.destinationAccountId() == null) {
            throw new TransactionValidationException("Source and destination accounts are required");
        }
        if (command.sourceAccountId().equals(command.destinationAccountId())) {
            throw new TransactionValidationException("Source and destination accounts must be different");
        }
        FinancialOperation existing = findIdempotent(command.idempotencyKey());
        if (existing != null) {
            return existing;
        }
        UUID firstId = command.sourceAccountId().compareTo(command.destinationAccountId()) <= 0
                ? command.sourceAccountId() : command.destinationAccountId();
        UUID secondId = firstId.equals(command.sourceAccountId())
                ? command.destinationAccountId() : command.sourceAccountId();
        Account first = lockAccount(firstId);
        Account second = lockAccount(secondId);
        Account source = first.getId().equals(command.sourceAccountId()) ? first : second;
        Account destination = first.getId().equals(command.destinationAccountId()) ? first : second;
        source.debit(amount, clock);
        destination.credit(amount, clock);
        accounts.save(source);
        accounts.save(destination);
        LocalDateTime now = LocalDateTime.now(clock);
        UUID operationId = UUID.randomUUID();
        FinancialOperation operation = new FinancialOperation(
                operationId, OperationType.TRANSFER, source.getId(), destination.getId(), amount,
                "COMPLETED", normalizedKey(command.idempotencyKey()), now, List.of());
        FinancialMovement debit = new FinancialMovement(
                UUID.randomUUID(), operationId, source.getId(), MovementType.DEBIT,
                amount, source.getBalance(), now);
        FinancialMovement credit = new FinancialMovement(
                UUID.randomUUID(), operationId, destination.getId(), MovementType.CREDIT,
                amount, destination.getBalance(), now);
        return transactions.save(operation, List.of(debit, credit));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FinancialOperation> list() {
        return transactions.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FinancialMovement> movementsByAccount(UUID accountId) {
        if (!accounts.findById(accountId).isPresent()) {
            throw new AccountNotFoundException(accountId);
        }
        return transactions.findMovementsByAccount(accountId);
    }

    private Account lockAccount(UUID id) {
        if (id == null) {
            throw new TransactionValidationException("Account is required");
        }
        return accounts.findByIdForUpdate(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    private FinancialOperation findIdempotent(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        return transactions.findByIdempotencyKey(normalizedKey(idempotencyKey)).orElse(null);
    }

    private static String normalizedKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        return idempotencyKey.trim();
    }

    private static BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new TransactionValidationException("Amount must be greater than zero");
        }
        if (amount.scale() > 2) {
            throw new TransactionValidationException("Amount must have at most 2 decimal places");
        }
        return amount.setScale(2);
    }
}
