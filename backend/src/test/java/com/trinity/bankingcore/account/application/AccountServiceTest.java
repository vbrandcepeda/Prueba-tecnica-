package com.trinity.bankingcore.account.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.trinity.bankingcore.account.application.port.in.AccountCommand;
import com.trinity.bankingcore.account.application.port.in.ManageAccountsUseCase;
import com.trinity.bankingcore.account.application.port.out.AccountNumberGenerator;
import com.trinity.bankingcore.account.application.port.out.AccountRepository;
import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountNotFoundException;
import com.trinity.bankingcore.account.domain.AccountNumberAlreadyExistsException;
import com.trinity.bankingcore.account.domain.AccountStateException;
import com.trinity.bankingcore.account.domain.AccountStatus;
import com.trinity.bankingcore.account.domain.AccountType;
import com.trinity.bankingcore.customer.application.port.in.CustomerCommand;
import com.trinity.bankingcore.customer.application.port.in.ManageCustomersUseCase;
import com.trinity.bankingcore.customer.domain.Customer;
import com.trinity.bankingcore.customer.domain.CustomerNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void retriesAfterDatabaseNumberCollisionAndPersistsAUniqueNumber() {
        UUID customerId = UUID.randomUUID();
        InMemoryAccounts accounts = new InMemoryAccounts(true);
        AccountNumberGenerator numbers = new SequenceNumbers("5300000001", "5300000002");
        AccountService service = new AccountService(accounts, numbers, knownCustomer(customerId), CLOCK);

        Account created = service.create(new AccountCommand(customerId, AccountType.SAVINGS, false));

        assertEquals("5300000002", created.getNumber());
        assertEquals(1, accounts.values.size());
    }

    @Test
    void rejectsAccountCreationForUnknownCustomer() {
        ManageCustomersUseCase missingCustomer = new MissingCustomerUseCase();
        AccountService service = new AccountService(new InMemoryAccounts(false), new SequenceNumbers("5300000001"), missingCustomer, CLOCK);

        assertThrows(
                CustomerNotFoundException.class,
                () -> service.create(new AccountCommand(UUID.randomUUID(), AccountType.SAVINGS, false)));
    }

    @Test
    void managesAccountQueriesGmfAndPermittedStateTransitions() {
        UUID customerId = UUID.randomUUID();
        InMemoryAccounts accounts = new InMemoryAccounts(false);
        Account account = Account.create(customerId, AccountType.SAVINGS, "5300000003", false, CLOCK);
        accounts.values.add(account);
        AccountService service = new AccountService(
                accounts, new SequenceNumbers("5300000004"), knownCustomer(customerId), CLOCK);

        assertEquals(account, service.get(account.getId()));
        assertEquals(List.of(account), service.list());
        assertEquals(List.of(account), service.listByCustomer(customerId));
        assertEquals(true, service.updateGmfExempt(account.getId(), true).isGmfExempt());
        assertEquals(AccountStatus.INACTIVE, service.inactivate(account.getId()).getStatus());
        assertEquals(AccountStatus.ACTIVE, service.activate(account.getId()).getStatus());
        assertEquals(AccountStatus.CANCELLED, service.cancel(account.getId()).getStatus());
        assertThrows(AccountStateException.class, () -> service.cancel(account.getId()));
    }

    @Test
    void rejectsAdministrativeChangesForMissingAccountsAndExhaustedNumberRetries() {
        UUID missingId = UUID.randomUUID();
        InMemoryAccounts accounts = new InMemoryAccounts(false);
        AccountService service = new AccountService(
                accounts, new SequenceNumbers("5300000005"), knownCustomer(UUID.randomUUID()), CLOCK);

        assertThrows(AccountNotFoundException.class, () -> service.get(missingId));
        assertThrows(AccountNotFoundException.class, () -> service.updateGmfExempt(missingId, true));
        assertThrows(AccountNotFoundException.class, () -> service.activate(missingId));
        assertThrows(AccountNotFoundException.class, () -> service.inactivate(missingId));
        assertThrows(AccountNotFoundException.class, () -> service.cancel(missingId));
        assertThrows(CustomerNotFoundException.class, () -> service.listByCustomer(missingId));

        UUID customerId = UUID.randomUUID();
        accounts.values.add(Account.create(customerId, AccountType.SAVINGS, "5300000006", false, CLOCK));
        AccountService retriesExhausted = new AccountService(
                accounts,
                new SequenceNumbers(
                        "5300000006", "5300000006", "5300000006", "5300000006",
                        "5300000006", "5300000006", "5300000006", "5300000006"),
                knownCustomer(customerId),
                CLOCK);
        assertThrows(
                AccountNumberAlreadyExistsException.class,
                () -> retriesExhausted.create(new AccountCommand(customerId, AccountType.SAVINGS, false)));
    }

    private ManageCustomersUseCase knownCustomer(UUID id) {
        Customer customer = Customer.reconstitute(
                id, "CC", "123", "Ana Maria", "Lopez", null, LocalDate.of(1990, 1, 1),
                LocalDateTime.now(CLOCK), LocalDateTime.now(CLOCK));
        return new SingleCustomerUseCase(customer);
    }

    private static class SequenceNumbers implements AccountNumberGenerator {
        private final Deque<String> values;

        private SequenceNumbers(String... values) {
            this.values = new ArrayDeque<>(List.of(values));
        }

        @Override
        public String next(AccountType type) {
            return values.removeFirst();
        }
    }

    private static class InMemoryAccounts implements AccountRepository {
        private final List<Account> values = new ArrayList<>();
        private boolean collision;

        private InMemoryAccounts(boolean collision) {
            this.collision = collision;
        }

        @Override
        public Account save(Account account) {
            if (collision) {
                collision = false;
                throw new AccountNumberAlreadyExistsException();
            }
            values.removeIf(value -> value.getId().equals(account.getId()));
            values.add(account);
            return account;
        }

        @Override public Account saveAdministrative(Account account) { return save(account); }
        @Override public Account saveBalances(Account account) { return save(account); }

        @Override public Optional<Account> findById(UUID id) { return values.stream().filter(a -> a.getId().equals(id)).findFirst(); }
        @Override public Optional<Account> findByIdForUpdate(UUID id) { return findById(id); }
        @Override public List<Account> findByCustomerId(UUID customerId) { return values.stream().filter(a -> a.getCustomerId().equals(customerId)).toList(); }
        @Override public List<Account> findAll() { return List.copyOf(values); }
        @Override public boolean existsByNumber(String number) { return values.stream().anyMatch(a -> a.getNumber().equals(number)); }
        @Override public boolean existsByCustomerId(UUID customerId) { return !findByCustomerId(customerId).isEmpty(); }
    }

    private static class SingleCustomerUseCase implements ManageCustomersUseCase {
        private final Customer customer;
        private SingleCustomerUseCase(Customer customer) { this.customer = customer; }
        @Override public Customer get(UUID id) { if (customer.getId().equals(id)) return customer; throw new CustomerNotFoundException(id); }
        @Override public Customer create(CustomerCommand command) { throw new UnsupportedOperationException(); }
        @Override public List<Customer> list() { return List.of(customer); }
        @Override public Customer update(UUID id, CustomerCommand command) { throw new UnsupportedOperationException(); }
        @Override public void delete(UUID id) { throw new UnsupportedOperationException(); }
    }

    private static class MissingCustomerUseCase implements ManageCustomersUseCase {
        @Override public Customer get(UUID id) { throw new CustomerNotFoundException(id); }
        @Override public Customer create(CustomerCommand command) { throw new UnsupportedOperationException(); }
        @Override public List<Customer> list() { return List.of(); }
        @Override public Customer update(UUID id, CustomerCommand command) { throw new UnsupportedOperationException(); }
        @Override public void delete(UUID id) { throw new UnsupportedOperationException(); }
    }
}
