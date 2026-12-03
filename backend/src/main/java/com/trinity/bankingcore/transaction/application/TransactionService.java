package com.trinity.bankingcore.transaction.application;

import com.trinity.bankingcore.account.application.port.out.AccountRepository;
import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountNotFoundException;
import com.trinity.bankingcore.transaction.application.port.in.ManageTransactionsUseCase;
import com.trinity.bankingcore.transaction.application.port.in.CorrectTransactionCommand;
import com.trinity.bankingcore.transaction.application.port.in.TransactionCommand;
import com.trinity.bankingcore.transaction.application.port.out.TransactionRepository;
import com.trinity.bankingcore.transaction.domain.FinancialMovement;
import com.trinity.bankingcore.transaction.domain.FinancialOperation;
import com.trinity.bankingcore.transaction.domain.AccountStatement;
import com.trinity.bankingcore.transaction.domain.IdempotencyConflictException;
import com.trinity.bankingcore.transaction.domain.MovementType;
import com.trinity.bankingcore.transaction.domain.OperationType;
import com.trinity.bankingcore.transaction.domain.TransactionValidationException;
import com.trinity.bankingcore.transaction.domain.TransactionCorrection;
import com.trinity.bankingcore.transaction.domain.TransactionNotFoundException;
import com.trinity.bankingcore.transaction.domain.TransactionStateException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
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
        String hash = fingerprint(OperationType.DEPOSIT, command.sourceAccountId(), null, amount);
        lockIdempotency(command.idempotencyKey());
        FinancialOperation existing = findIdempotent(command.idempotencyKey());
        if (existing != null) {
            verifyFingerprint(existing, hash);
            return existing;
        }
        Account account = lockAccount(command.sourceAccountId());
        account.credit(amount, clock);
        accounts.saveBalances(account);
        LocalDateTime now = LocalDateTime.now(clock);
        UUID operationId = UUID.randomUUID();
        FinancialOperation operation = new FinancialOperation(
                operationId, OperationType.DEPOSIT, account.getId(), null, amount,
                "COMPLETED", normalizedKey(command.idempotencyKey()), hash, null,
                null, null, command.initiatedBy(), now, List.of());
        FinancialMovement movement = new FinancialMovement(
                UUID.randomUUID(), operationId, account.getId(), MovementType.CREDIT,
                amount, account.getBalance(), now);
        return transactions.save(operation, List.of(movement));
    }

    @Override
    public FinancialOperation withdraw(TransactionCommand command) {
        BigDecimal amount = validateAmount(command.amount());
        String hash = fingerprint(OperationType.WITHDRAWAL, command.sourceAccountId(), null, amount);
        lockIdempotency(command.idempotencyKey());
        FinancialOperation existing = findIdempotent(command.idempotencyKey());
        if (existing != null) {
            verifyFingerprint(existing, hash);
            return existing;
        }
        Account account = lockAccount(command.sourceAccountId());
        account.debit(amount, clock);
        accounts.saveBalances(account);
        LocalDateTime now = LocalDateTime.now(clock);
        UUID operationId = UUID.randomUUID();
        FinancialOperation operation = new FinancialOperation(
                operationId, OperationType.WITHDRAWAL, account.getId(), null, amount,
                "COMPLETED", normalizedKey(command.idempotencyKey()), hash, null,
                null, null, command.initiatedBy(), now, List.of());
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
        String hash = fingerprint(OperationType.TRANSFER,
                command.sourceAccountId(), command.destinationAccountId(), amount);
        lockIdempotency(command.idempotencyKey());
        FinancialOperation existing = findIdempotent(command.idempotencyKey());
        if (existing != null) {
            verifyFingerprint(existing, hash);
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
        accounts.saveBalances(source);
        accounts.saveBalances(destination);
        LocalDateTime now = LocalDateTime.now(clock);
        UUID operationId = UUID.randomUUID();
        FinancialOperation operation = new FinancialOperation(
                operationId, OperationType.TRANSFER, source.getId(), destination.getId(), amount,
                "COMPLETED", normalizedKey(command.idempotencyKey()), hash, null,
                null, null, command.initiatedBy(), now, List.of());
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
    public FinancialOperation get(UUID operationId) {
        return transactions.findById(operationId)
                .orElseThrow(() -> new TransactionNotFoundException(operationId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FinancialMovement> movementsByAccount(UUID accountId) {
        if (!accounts.findById(accountId).isPresent()) {
            throw new AccountNotFoundException(accountId);
        }
        return transactions.findMovementsByAccount(accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountStatement statement(UUID accountId) {
        return statement(accountId, null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountStatement statement(UUID accountId, LocalDateTime from, LocalDateTime to) {
        Account account = accounts.findById(accountId).orElseThrow(() -> new AccountNotFoundException(accountId));
        List<FinancialMovement> allMovements = transactions.findMovementsByAccount(accountId);
        List<FinancialMovement> movements = allMovements.stream()
                .filter(movement -> from == null || !movement.occurredAt().isBefore(from))
                .filter(movement -> to == null || !movement.occurredAt().isAfter(to))
                .toList();
        List<FinancialMovement> priorMovements = allMovements.stream()
                .filter(movement -> from != null && movement.occurredAt().isBefore(from))
                .toList();
        BigDecimal net = BigDecimal.ZERO;
        for (FinancialMovement movement : priorMovements) {
            if (movement.type() == MovementType.CREDIT) {
                net = net.add(movement.amount());
            } else {
                net = net.subtract(movement.amount());
            }
        }
        BigDecimal opening = net.setScale(2);
        BigDecimal periodNet = BigDecimal.ZERO;
        for (FinancialMovement movement : movements) {
            if (movement.type() == MovementType.CREDIT) {
                periodNet = periodNet.add(movement.amount());
            } else {
                periodNet = periodNet.subtract(movement.amount());
            }
        }
        BigDecimal closing = opening.add(periodNet).setScale(2);
        if (to == null) {
            closing = account.getBalance().setScale(2);
        }
        return new AccountStatement(accountId, opening, closing, LocalDateTime.now(clock), movements);
    }

    @Override
    public FinancialOperation reverse(UUID operationId, String idempotencyKey, String reason, String initiatedBy) {
        String key = requiredIdempotencyKey(idempotencyKey);
        String normalizedReason = requiredReason(reason);
        String hash = fingerprint("REVERSE|%s|%s".formatted(operationId, normalizedReason));
        lockIdempotency(key);

        FinancialOperation existing = findIdempotent(key);
        if (existing != null) {
            verifyFingerprint(existing, hash);
            if (!operationId.equals(existing.correctionOfOperationId())) {
                throw new IdempotencyConflictException();
            }
            return existing;
        }

        FinancialOperation original = transactions.lockAndFindById(operationId)
                .orElseThrow(() -> new TransactionNotFoundException(operationId));
        ensureCorrectable(original);
        Map<UUID, Account> lockedAccounts = lockAccounts(
                original.sourceAccountId(), original.destinationAccountId());
        OperationType compensationType = original.type() == OperationType.DEPOSIT
                ? OperationType.WITHDRAWAL
                : original.type() == OperationType.WITHDRAWAL
                        ? OperationType.DEPOSIT
                        : OperationType.TRANSFER;
        UUID compensationSource = original.type() == OperationType.TRANSFER
                ? original.destinationAccountId() : original.sourceAccountId();
        UUID compensationDestination = original.type() == OperationType.TRANSFER
                ? original.sourceAccountId() : null;

        return applyAndSave(
                compensationType, compensationSource, compensationDestination, original.amount(),
                key, hash, operationId, null, normalizedReason, initiatedBy,
                LocalDateTime.now(clock), lockedAccounts);
    }

    public FinancialOperation reverse(UUID operationId, String idempotencyKey, String reason) {
        return reverse(operationId, idempotencyKey, reason, "legacy");
    }

    @Override
    public TransactionCorrection correct(
            UUID operationId, CorrectTransactionCommand command, String initiatedBy) {
        if (command == null) {
            throw new TransactionValidationException("Correction details are required");
        }
        String key = requiredIdempotencyKey(command.idempotencyKey());
        String reason = requiredReason(command.reason());
        BigDecimal amount = validateAmount(command.amount());
        String hash = fingerprint("CORRECT|%s|%s|%s|%s|%s".formatted(
                operationId,
                command.sourceAccountId(),
                command.destinationAccountId() == null ? "" : command.destinationAccountId(),
                amount.toPlainString(),
                reason));
        lockIdempotency(key);

        FinancialOperation existing = findIdempotent(key);
        if (existing != null) {
            verifyFingerprint(existing, hash);
            if (!operationId.equals(existing.correctionOfOperationId())) {
                throw new IdempotencyConflictException();
            }
            FinancialOperation replacement = transactions.findReplacementFor(operationId)
                    .orElseThrow(() -> new IllegalStateException(
                            "A committed correction must include its replacement operation"));
            return new TransactionCorrection(operationId, reason, existing, replacement);
        }

        FinancialOperation original = transactions.lockAndFindById(operationId)
                .orElseThrow(() -> new TransactionNotFoundException(operationId));
        ensureCorrectable(original);
        validateReplacement(original.type(), command);
        Map<UUID, Account> lockedAccounts = lockAccounts(
                original.sourceAccountId(),
                original.destinationAccountId(),
                command.sourceAccountId(),
                command.destinationAccountId());
        LocalDateTime now = LocalDateTime.now(clock);

        OperationType compensationType = original.type() == OperationType.DEPOSIT
                ? OperationType.WITHDRAWAL
                : original.type() == OperationType.WITHDRAWAL
                        ? OperationType.DEPOSIT
                        : OperationType.TRANSFER;
        UUID compensationSource = original.type() == OperationType.TRANSFER
                ? original.destinationAccountId() : original.sourceAccountId();
        UUID compensationDestination = original.type() == OperationType.TRANSFER
                ? original.sourceAccountId() : null;
        FinancialOperation compensation = applyAndSave(
                compensationType, compensationSource, compensationDestination, original.amount(),
                key, hash, operationId, null, reason, initiatedBy, now, lockedAccounts);
        FinancialOperation replacement = applyAndSave(
                original.type(), command.sourceAccountId(), command.destinationAccountId(), amount,
                null, null, null, operationId, reason, initiatedBy, now, lockedAccounts);
        return new TransactionCorrection(operationId, reason, compensation, replacement);
    }

    public TransactionCorrection correct(UUID operationId, CorrectTransactionCommand command) {
        return correct(operationId, command, "legacy");
    }

    private void ensureCorrectable(FinancialOperation original) {
        if (original.correctionOfOperationId() != null) {
            throw new TransactionStateException("Compensation operations cannot be corrected or reversed");
        }
        if (transactions.existsCorrectionOf(original.id())
                || transactions.existsReplacementFor(original.id())) {
            throw new TransactionStateException("Operation already has a compensation or replacement");
        }
    }

    private static void validateReplacement(
            OperationType originalType, CorrectTransactionCommand command) {
        if (command.sourceAccountId() == null) {
            throw new TransactionValidationException("A replacement source account is required");
        }
        if (originalType == OperationType.TRANSFER) {
            if (command.destinationAccountId() == null) {
                throw new TransactionValidationException("A replacement destination account is required");
            }
            if (command.sourceAccountId().equals(command.destinationAccountId())) {
                throw new TransactionValidationException("Source and destination accounts must be different");
            }
        } else if (command.destinationAccountId() != null) {
            throw new TransactionValidationException("Only a transfer can have a destination account");
        }
    }

    private Map<UUID, Account> lockAccounts(UUID... accountIds) {
        TreeSet<UUID> orderedIds = new TreeSet<>();
        for (UUID accountId : accountIds) {
            if (accountId != null) {
                orderedIds.add(accountId);
            }
        }
        Map<UUID, Account> locked = new HashMap<>();
        for (UUID accountId : orderedIds) {
            locked.put(accountId, lockAccount(accountId));
        }
        return locked;
    }

    private FinancialOperation applyAndSave(
            OperationType type,
            UUID sourceAccountId,
            UUID destinationAccountId,
            BigDecimal amount,
            String idempotencyKey,
            String idempotencyHash,
            UUID correctionOfOperationId,
            UUID replacementForOperationId,
            String correctionReason,
            String initiatedBy,
            LocalDateTime occurredAt,
            Map<UUID, Account> lockedAccounts) {
        BigDecimal normalizedAmount = validateAmount(amount);
        UUID operationId = UUID.randomUUID();
        List<FinancialMovement> movements = new ArrayList<>(2);
        Account source = lockedAccount(lockedAccounts, sourceAccountId);

        if (type == OperationType.DEPOSIT) {
            source.credit(normalizedAmount, clock);
            accounts.saveBalances(source);
            movements.add(new FinancialMovement(
                    UUID.randomUUID(), operationId, source.getId(), MovementType.CREDIT,
                    normalizedAmount, source.getBalance(), occurredAt));
        } else if (type == OperationType.WITHDRAWAL) {
            source.debit(normalizedAmount, clock);
            accounts.saveBalances(source);
            movements.add(new FinancialMovement(
                    UUID.randomUUID(), operationId, source.getId(), MovementType.DEBIT,
                    normalizedAmount, source.getBalance(), occurredAt));
        } else {
            if (destinationAccountId == null || sourceAccountId.equals(destinationAccountId)) {
                throw new TransactionValidationException("Transfer accounts must be different and present");
            }
            Account destination = lockedAccount(lockedAccounts, destinationAccountId);
            source.debit(normalizedAmount, clock);
            destination.credit(normalizedAmount, clock);
            accounts.saveBalances(source);
            accounts.saveBalances(destination);
            movements.add(new FinancialMovement(
                    UUID.randomUUID(), operationId, source.getId(), MovementType.DEBIT,
                    normalizedAmount, source.getBalance(), occurredAt));
            movements.add(new FinancialMovement(
                    UUID.randomUUID(), operationId, destination.getId(), MovementType.CREDIT,
                    normalizedAmount, destination.getBalance(), occurredAt));
        }

        FinancialOperation operation = new FinancialOperation(
                operationId, type, sourceAccountId, destinationAccountId, normalizedAmount,
                "COMPLETED", idempotencyKey, idempotencyHash, correctionOfOperationId,
                replacementForOperationId, correctionReason, initiatedBy, occurredAt, List.of());
        return transactions.save(operation, movements);
    }

    private static Account lockedAccount(Map<UUID, Account> lockedAccounts, UUID accountId) {
        if (accountId == null) {
            throw new TransactionValidationException("Account is required");
        }
        Account account = lockedAccounts.get(accountId);
        if (account == null) {
            throw new AccountNotFoundException(accountId);
        }
        return account;
    }

    private static String requiredIdempotencyKey(String idempotencyKey) {
        String key = normalizedKey(idempotencyKey);
        if (key == null) {
            throw new TransactionValidationException("Idempotency key is required");
        }
        if (key.length() > 100) {
            throw new TransactionValidationException("Idempotency key must not exceed 100 characters");
        }
        return key;
    }

    private static String requiredReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new TransactionValidationException("A correction reason is required");
        }
        String normalizedReason = reason.trim();
        if (normalizedReason.length() > 500) {
            throw new TransactionValidationException("Correction reason must not exceed 500 characters");
        }
        return normalizedReason;
    }

    private Account lockAccount(UUID id) {
        if (id == null) {
            throw new TransactionValidationException("Account is required");
        }
        return accounts.findByIdForUpdate(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    private void lockIdempotency(String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            transactions.acquireIdempotencyLock(normalizedKey(idempotencyKey));
        }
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

    private static void verifyFingerprint(FinancialOperation existing, String fingerprint) {
        if (!fingerprint.equals(existing.idempotencyHash())) {
            throw new IdempotencyConflictException();
        }
    }

    private static String fingerprint(
            OperationType type, UUID source, UUID destination, BigDecimal amount) {
        String raw = "%s|%s|%s|%s".formatted(
                type.name(),
                source,
                destination == null ? "" : destination,
                amount.setScale(2).toPlainString());
        return fingerprint(raw);
    }

    private static String fingerprint(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to calculate idempotency fingerprint", exception);
        }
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
