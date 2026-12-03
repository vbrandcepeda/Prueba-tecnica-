package com.trinity.bankingcore.transaction.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.trinity.bankingcore.account.application.port.out.AccountRepository;
import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountNotFoundException;
import com.trinity.bankingcore.account.domain.AccountStateException;
import com.trinity.bankingcore.account.domain.AccountStatus;
import com.trinity.bankingcore.account.domain.AccountType;
import com.trinity.bankingcore.transaction.application.port.in.TransactionCommand;
import com.trinity.bankingcore.transaction.application.port.in.CorrectTransactionCommand;
import com.trinity.bankingcore.transaction.application.port.out.TransactionRepository;
import com.trinity.bankingcore.transaction.domain.AccountStatement;
import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import com.trinity.bankingcore.transaction.domain.IdempotencyConflictException;
import com.trinity.bankingcore.transaction.domain.MovementType;
import com.trinity.bankingcore.transaction.domain.OperationType;
import com.trinity.bankingcore.transaction.domain.TransactionValidationException;
import com.trinity.bankingcore.transaction.domain.TransactionCorrection;
import com.trinity.bankingcore.transaction.domain.TransactionStateException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final InMemoryTransactions transactions = new InMemoryTransactions();
    private final TransactionService service = new TransactionService(accounts, transactions, CLOCK);

    @BeforeEach
    void resetRepositories() {
        accounts.values.clear();
        transactions.operations.clear();
        transactions.movements.clear();
        transactions.locks.clear();
    }

    @Test
    void depositsAndRetriesIdempotentlyButRejectsAKeyReusedForDifferentContent() {
        Account account = account(AccountType.SAVINGS, "5300000001", "0.00");

        FinancialOperation first = service.deposit(command(account, null, "25.50", " deposit-1 "));
        FinancialOperation retry = service.deposit(command(account, null, "25.5", "deposit-1"));

        assertEquals(first.id(), retry.id());
        assertEquals("deposit-1", first.idempotencyKey());
        assertEquals(new BigDecimal("25.50"), account.getBalance());
        assertEquals(MovementType.CREDIT, first.movements().get(0).type());
        assertThrows(
                IdempotencyConflictException.class,
                () -> service.deposit(command(account, null, "26.00", "deposit-1")));
    }

    @Test
    void validatesAmountsAndAllowsDepositsWithoutAnIdempotencyKey() {
        Account account = account(AccountType.SAVINGS, "5300000002", "0.00");

        FinancialOperation operation = service.deposit(command(account, null, "2", null));

        assertNull(operation.idempotencyKey());
        assertEquals(new BigDecimal("2.00"), account.getBalance());
        assertThrows(TransactionValidationException.class,
                () -> service.deposit(command(account, null, null, null)));
        assertThrows(TransactionValidationException.class,
                () -> service.deposit(command(account, null, "0.00", null)));
        assertThrows(TransactionValidationException.class,
                () -> service.deposit(command(account, null, "1.001", null)));
    }

    @Test
    void withdrawsOnlyAvailableFundsAndPreservesTheDebitMovement() {
        Account account = account(AccountType.SAVINGS, "5300000003", "20.00");

        FinancialOperation operation = service.withdraw(command(account, null, "8.25", "withdraw-1"));

        assertEquals(new BigDecimal("11.75"), account.getBalance());
        assertEquals(MovementType.DEBIT, operation.movements().get(0).type());
        assertThrows(AccountStateException.class,
                () -> service.withdraw(command(account, null, "12.00", "withdraw-2")));
        assertThrows(TransactionValidationException.class,
                () -> service.withdraw(new TransactionCommand(null, null, new BigDecimal("1.00"), null)));
    }

    @Test
    void transfersAtomicallyAndValidatesBothAccountIdsAndAvailableBalance() {
        Account source = account(AccountType.SAVINGS, "5300000004", "40.00");
        Account destination = account(AccountType.CHECKING, "3300000001", "3.00");

        FinancialOperation operation = service.transfer(command(source, destination, "15.00", "transfer-1"));

        assertEquals(new BigDecimal("25.00"), source.getBalance());
        assertEquals(new BigDecimal("18.00"), destination.getBalance());
        assertEquals(2, operation.movements().size());
        assertEquals(MovementType.DEBIT, operation.movements().get(0).type());
        assertEquals(MovementType.CREDIT, operation.movements().get(1).type());
        assertThrows(AccountStateException.class,
                () -> service.transfer(command(source, destination, "30.00", "transfer-2")));
        assertThrows(TransactionValidationException.class,
                () -> service.transfer(new TransactionCommand(null, destination.getId(), BigDecimal.ONE, null)));
        assertThrows(TransactionValidationException.class,
                () -> service.transfer(new TransactionCommand(source.getId(), null, BigDecimal.ONE, null)));
        assertThrows(TransactionValidationException.class,
                () -> service.transfer(new TransactionCommand(
                        source.getId(), source.getId(), BigDecimal.ONE, null)));
        assertThrows(AccountNotFoundException.class,
                () -> service.transfer(new TransactionCommand(
                        source.getId(), UUID.randomUUID(), BigDecimal.ONE, null)));
    }

    @Test
    void listsOperationsAndRequiresAnExistingAccountForMovementQueries() {
        Account account = account(AccountType.SAVINGS, "5300000005", "0.00");
        FinancialOperation operation = service.deposit(command(account, null, "10.00", null));

        assertEquals(List.of(operation), service.list());
        assertEquals(operation, service.get(operation.id()));
        assertEquals(1, service.movementsByAccount(account.getId()).size());
        assertThrows(AccountNotFoundException.class, () -> service.movementsByAccount(UUID.randomUUID()));
        assertThrows(com.trinity.bankingcore.transaction.domain.TransactionNotFoundException.class,
                () -> service.get(UUID.randomUUID()));
    }

    @Test
    void statementsCalculateOpeningAndClosingBalancesForRequestedPeriods() {
        Account account = account(AccountType.SAVINGS, "5300000006", "150.00");
        LocalDateTime from = LocalDateTime.parse("2026-12-02T09:00:00");
        LocalDateTime to = LocalDateTime.parse("2026-12-02T10:00:00");
        transactions.movements.add(movement(account, MovementType.CREDIT, "100.00", from.minusDays(1)));
        transactions.movements.add(movement(account, MovementType.DEBIT, "20.00", from.minusHours(1)));
        transactions.movements.add(movement(account, MovementType.CREDIT, "30.00", from));
        transactions.movements.add(movement(account, MovementType.DEBIT, "10.00", to));
        transactions.movements.add(movement(account, MovementType.CREDIT, "50.00", to.plusHours(1)));

        AccountStatement period = service.statement(account.getId(), from, to);
        AccountStatement allToDate = service.statement(account.getId());

        assertEquals(new BigDecimal("80.00"), period.openingBalance());
        assertEquals(new BigDecimal("100.00"), period.closingBalance());
        assertEquals(2, period.movements().size());
        assertEquals(new BigDecimal("150.00"), allToDate.closingBalance());
        assertEquals(5, allToDate.movements().size());
        assertThrows(AccountNotFoundException.class,
                () -> service.statement(UUID.randomUUID(), from, to));
    }

    @Test
    void reverseCreatesAuditableCompensationsForEachOperationType() {
        Account depositAccount = account(AccountType.SAVINGS, "5300000007", "30.00");
        Account withdrawalAccount = account(AccountType.SAVINGS, "5300000008", "5.00");
        Account transferSource = account(AccountType.SAVINGS, "5300000009", "2.00");
        Account transferDestination = account(AccountType.SAVINGS, "5300000010", "12.00");
        FinancialOperation deposit = original(OperationType.DEPOSIT, depositAccount, null, "10.00");
        FinancialOperation withdrawal = original(OperationType.WITHDRAWAL, withdrawalAccount, null, "5.00");
        FinancialOperation transfer = original(OperationType.TRANSFER, transferSource, transferDestination, "8.00");
        transactions.operations.put(deposit.id(), deposit);
        transactions.operations.put(withdrawal.id(), withdrawal);
        transactions.operations.put(transfer.id(), transfer);

        FinancialOperation depositCorrection = service.reverse(deposit.id(), "reverse-deposit", "customer request");
        FinancialOperation retry = service.reverse(deposit.id(), "reverse-deposit", "customer request");
        FinancialOperation withdrawalCorrection = service.reverse(
                withdrawal.id(), "reverse-withdrawal", "customer request");
        FinancialOperation transferCorrection = service.reverse(transfer.id(), "reverse-transfer", "customer request");

        assertEquals(OperationType.WITHDRAWAL, depositCorrection.type());
        assertEquals(OperationType.DEPOSIT, withdrawalCorrection.type());
        assertEquals(OperationType.TRANSFER, transferCorrection.type());
        assertEquals(depositCorrection.id(), retry.id());
        assertEquals(deposit.id(), depositCorrection.correctionOfOperationId());
        assertEquals("customer request", depositCorrection.correctionReason());
        assertEquals(new BigDecimal("20.00"), depositAccount.getBalance());
        assertEquals(new BigDecimal("10.00"), withdrawalAccount.getBalance());
        assertEquals(new BigDecimal("10.00"), transferSource.getBalance());
        assertEquals(new BigDecimal("4.00"), transferDestination.getBalance());
        assertThrows(TransactionStateException.class,
                () -> service.reverse(deposit.id(), "reverse-deposit-again", "duplicate"));
    }

    @Test
    void reversalRejectsMissingKeyMissingOperationAndInsufficientFunds() {
        Account account = account(AccountType.SAVINGS, "5300000011", "5.00");
        FinancialOperation deposit = original(OperationType.DEPOSIT, account, null, "10.00");
        transactions.operations.put(deposit.id(), deposit);

        assertThrows(TransactionValidationException.class, () -> service.reverse(deposit.id(), " ", "reason"));
        assertThrows(com.trinity.bankingcore.transaction.domain.TransactionNotFoundException.class,
                () -> service.reverse(UUID.randomUUID(), "missing-operation", "reason"));
        assertThrows(AccountStateException.class, () -> service.reverse(deposit.id(), "cannot-reverse", "reason"));
    }

    @Test
    void correctionCompensatesAndReplacesAtomicallyAndRetriesIdempotently() {
        Account account = account(AccountType.SAVINGS, "5300000015", "30.00");
        FinancialOperation original = original(OperationType.DEPOSIT, account, null, "10.00");
        transactions.operations.put(original.id(), original);
        CorrectTransactionCommand command = new CorrectTransactionCommand(
                account.getId(), null, new BigDecimal("12.00"), "Correct amount", "correction-1");

        TransactionCorrection correction = service.correct(original.id(), command);
        TransactionCorrection retry = service.correct(original.id(), command);

        assertEquals(correction.compensation().id(), retry.compensation().id());
        assertEquals(correction.replacement().id(), retry.replacement().id());
        assertEquals(OperationType.WITHDRAWAL, correction.compensation().type());
        assertEquals(original.id(), correction.compensation().correctionOfOperationId());
        assertEquals("Correct amount", correction.compensation().correctionReason());
        assertEquals(OperationType.DEPOSIT, correction.replacement().type());
        assertEquals(original.id(), correction.replacement().replacementForOperationId());
        assertEquals("Correct amount", correction.replacement().correctionReason());
        assertEquals(new BigDecimal("32.00"), account.getBalance());
        assertEquals(3, transactions.operations.size());
        assertThrows(IdempotencyConflictException.class, () -> service.correct(original.id(),
                new CorrectTransactionCommand(
                        account.getId(), null, new BigDecimal("13.00"), "Correct amount", "correction-1")));
        assertThrows(TransactionStateException.class, () -> service.reverse(original.id(), "another-key", "second"));
    }

    @Test
    void correctionCanReplaceTransferAccountsAndRejectsInsufficientCompensationFunds() {
        Account originalSource = account(AccountType.SAVINGS, "5300000016", "40.00");
        Account originalDestination = account(AccountType.SAVINGS, "5300000017", "10.00");
        Account replacementSource = account(AccountType.SAVINGS, "5300000018", "20.00");
        Account replacementDestination = account(AccountType.SAVINGS, "5300000019", "0.00");
        FinancialOperation original = original(
                OperationType.TRANSFER, originalSource, originalDestination, "10.00");
        transactions.operations.put(original.id(), original);

        TransactionCorrection correction = service.correct(original.id(), new CorrectTransactionCommand(
                replacementSource.getId(), replacementDestination.getId(), new BigDecimal("12.00"),
                "Correct destination", "correction-transfer"));

        assertEquals(new BigDecimal("50.00"), originalSource.getBalance());
        assertEquals(new BigDecimal("0.00"), originalDestination.getBalance());
        assertEquals(new BigDecimal("8.00"), replacementSource.getBalance());
        assertEquals(new BigDecimal("12.00"), replacementDestination.getBalance());
        assertEquals(original.id(), correction.replacement().replacementForOperationId());
        assertEquals(2, correction.compensation().movements().size());
        assertEquals(2, correction.replacement().movements().size());

        Account depleted = account(AccountType.SAVINGS, "5300000020", "0.00");
        FinancialOperation spentDeposit = original(OperationType.DEPOSIT, depleted, null, "10.00");
        transactions.operations.put(spentDeposit.id(), spentDeposit);
        assertThrows(AccountStateException.class, () -> service.correct(
                spentDeposit.id(), new CorrectTransactionCommand(
                        depleted.getId(), null, new BigDecimal("9.00"), "Already spent", "correction-spent")));
        assertEquals(new BigDecimal("0.00"), depleted.getBalance());
        assertEquals(4, transactions.operations.size());
    }

    @Test
    void idempotencyFingerprintDistinguishesOperationTypeAndDestination() {
        Account source = account(AccountType.SAVINGS, "5300000012", "100.00");
        Account destination = account(AccountType.SAVINGS, "5300000013", "0.00");
        Account alternateDestination = account(AccountType.SAVINGS, "5300000014", "0.00");

        FinancialOperation transfer = service.transfer(command(source, destination, "10.00", "same-key"));
        FinancialOperation retry = service.transfer(command(source, destination, "10.0", "same-key"));

        assertEquals(transfer.id(), retry.id());
        assertNotNull(transfer.idempotencyHash());
        assertThrows(IdempotencyConflictException.class,
                () -> service.withdraw(command(source, null, "10.00", "same-key")));
        assertThrows(IdempotencyConflictException.class,
                () -> service.transfer(command(source, alternateDestination, "10.00", "same-key")));
    }

    private Account account(AccountType type, String number, String balance) {
        Account account = Account.reconstitute(
                UUID.randomUUID(),
                UUID.randomUUID(),
                number,
                type,
                AccountStatus.ACTIVE,
                new BigDecimal(balance),
                new BigDecimal(balance),
                false,
                LocalDateTime.now(CLOCK),
                LocalDateTime.now(CLOCK));
        accounts.values.put(account.getId(), account);
        return account;
    }

    private TransactionCommand command(Account source, Account destination, String amount, String key) {
        return new TransactionCommand(
                source == null ? null : source.getId(),
                destination == null ? null : destination.getId(),
                amount == null ? null : new BigDecimal(amount),
                key);
    }

    private FinancialOperation original(
            OperationType type, Account source, Account destination, String amount) {
        return new FinancialOperation(
                UUID.randomUUID(),
                type,
                source.getId(),
                destination == null ? null : destination.getId(),
                new BigDecimal(amount),
                "COMPLETED",
                null,
                null,
                null,
                LocalDateTime.now(CLOCK),
                List.of());
    }

    private FinancialMovement movement(
            Account account, MovementType type, String amount, LocalDateTime occurredAt) {
        return new FinancialMovement(
                UUID.randomUUID(),
                UUID.randomUUID(),
                account.getId(),
                type,
                new BigDecimal(amount),
                account.getBalance(),
                occurredAt);
    }

    private static final class InMemoryAccounts implements AccountRepository {
        private final Map<UUID, Account> values = new HashMap<>();

        @Override public Account save(Account account) { values.put(account.getId(), account); return account; }
        @Override public Account saveAdministrative(Account account) { return save(account); }
        @Override public Account saveBalances(Account account) { return save(account); }
        @Override public Optional<Account> findById(UUID id) { return Optional.ofNullable(values.get(id)); }
        @Override public Optional<Account> findByIdForUpdate(UUID id) { return findById(id); }
        @Override public List<Account> findByCustomerId(UUID customerId) {
            return values.values().stream().filter(account -> account.getCustomerId().equals(customerId)).toList();
        }
        @Override public List<Account> findAll() { return List.copyOf(values.values()); }
        @Override public boolean existsByNumber(String number) {
            return values.values().stream().anyMatch(account -> account.getNumber().equals(number));
        }
        @Override public boolean existsByCustomerId(UUID customerId) {
            return values.values().stream().anyMatch(account -> account.getCustomerId().equals(customerId));
        }
    }

    private static final class InMemoryTransactions implements TransactionRepository {
        private final Map<UUID, FinancialOperation> operations = new HashMap<>();
        private final List<FinancialMovement> movements = new ArrayList<>();
        private final List<String> locks = new ArrayList<>();

        @Override public Optional<FinancialOperation> findById(UUID id) {
            return Optional.ofNullable(operations.get(id));
        }
        @Override public Optional<FinancialOperation> findByIdForUpdate(UUID id) { return findById(id); }
        @Override public boolean existsCorrectionOf(UUID id) {
            return operations.values().stream().anyMatch(operation -> id.equals(operation.correctionOfOperationId()));
        }
        @Override public boolean existsReplacementFor(UUID id) {
            return operations.values().stream().anyMatch(operation -> id.equals(operation.replacementForOperationId()));
        }
        @Override public void acquireIdempotencyLock(String key) { locks.add(key); }
        @Override public Optional<FinancialOperation> findByIdempotencyKey(String key) {
            return operations.values().stream()
                    .filter(operation -> key.equals(operation.idempotencyKey()))
                    .findFirst();
        }
        @Override public Optional<FinancialOperation> findReplacementFor(UUID id) {
            return operations.values().stream()
                    .filter(operation -> id.equals(operation.replacementForOperationId()))
                    .findFirst();
        }
        @Override public FinancialOperation save(FinancialOperation operation, List<FinancialMovement> newMovements) {
            FinancialOperation saved = new FinancialOperation(
                    operation.id(),
                    operation.type(),
                    operation.sourceAccountId(),
                    operation.destinationAccountId(),
                    operation.amount(),
                    operation.status(),
                    operation.idempotencyKey(),
                    operation.idempotencyHash(),
                    operation.correctionOfOperationId(),
                    operation.replacementForOperationId(),
                    operation.correctionReason(),
                    operation.occurredAt(),
                    List.copyOf(newMovements));
            operations.put(saved.id(), saved);
            movements.addAll(newMovements);
            return saved;
        }
        @Override public List<FinancialOperation> findAll() { return List.copyOf(operations.values()); }
        @Override public List<FinancialMovement> findMovementsByAccount(UUID id) {
            return movements.stream().filter(movement -> id.equals(movement.accountId())).toList();
        }
    }
}
