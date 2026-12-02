package com.trinity.bankingcore.account.infrastructure.persistence;

import com.trinity.bankingcore.account.application.port.out.AccountRepository;
import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountNumberAlreadyExistsException;
import com.trinity.bankingcore.customer.application.port.out.CustomerAccountReferenceChecker;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.stereotype.Repository;
import java.sql.SQLException;

@Repository
class AccountPersistenceAdapter implements AccountRepository, CustomerAccountReferenceChecker {

    private final SpringDataAccountRepository repository;

    AccountPersistenceAdapter(SpringDataAccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public Account save(Account account) {
        try {
            return repository.saveAndFlush(AccountEntity.from(account)).toDomain();
        } catch (DataIntegrityViolationException exception) {
            Throwable root = exception.getMostSpecificCause();
            if (root instanceof SQLException sqlException) {
                String state = sqlException.getSQLState();
                if ("23505".equals(state)) {
                    throw new AccountNumberAlreadyExistsException();
                }
                if ("23503".equals(state)) {
                    throw new com.trinity.bankingcore.account.domain.AccountStateException(
                            "The account violates a referenced customer integrity constraint");
                }
                if ("23514".equals(state)) {
                    throw new com.trinity.bankingcore.account.domain.AccountValidationException(
                            "balance", "The account violates a financial integrity constraint");
                }
            }
            throw new com.trinity.bankingcore.account.domain.AccountStateException(
                    "The account could not be persisted due to a database integrity constraint");
        }
    }

    @Override
    public Account saveAdministrative(Account account) {
        AccountEntity entity = repository.findById(account.getId()).orElseThrow();
        entity.applyAdministrativeChange(account);
        return repository.saveAndFlush(entity).toDomain();
    }

    @Override
    public Account saveBalances(Account account) {
        AccountEntity entity = repository.findById(account.getId()).orElseThrow();
        entity.applyBalanceChange(account);
        return repository.saveAndFlush(entity).toDomain();
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return repository.findById(id).map(AccountEntity::toDomain);
    }

    @Override
    public Optional<Account> findByIdForUpdate(UUID id) {
        return repository.findByIdForUpdate(id).map(AccountEntity::toDomain);
    }

    @Override
    public List<Account> findByCustomerId(UUID customerId) {
        return repository.findByCustomerIdOrderByCreatedAtAsc(customerId).stream()
                .map(AccountEntity::toDomain)
                .toList();
    }

    @Override
    public List<Account> findAll() {
        return repository.findAllByOrderByCreatedAtAsc().stream()
                .map(AccountEntity::toDomain)
                .toList();
    }

    @Override
    public boolean existsByNumber(String number) {
        return repository.existsByNumber(number);
    }

    @Override
    public boolean existsByCustomerId(UUID customerId) {
        return repository.existsByCustomerId(customerId);
    }

    @Override
    public boolean hasAccountsFor(UUID customerId) {
        return existsByCustomerId(customerId);
    }
}
