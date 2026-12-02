package com.trinity.bankingcore.account.application;

import com.trinity.bankingcore.account.application.port.in.AccountCommand;
import com.trinity.bankingcore.account.application.port.in.ManageAccountsUseCase;
import com.trinity.bankingcore.account.application.port.out.AccountNumberGenerator;
import com.trinity.bankingcore.account.application.port.out.AccountRepository;
import com.trinity.bankingcore.account.domain.Account;
import com.trinity.bankingcore.account.domain.AccountNotFoundException;
import com.trinity.bankingcore.account.domain.AccountNumberAlreadyExistsException;
import com.trinity.bankingcore.customer.application.port.in.ManageCustomersUseCase;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountService implements ManageAccountsUseCase {

    private static final int NUMBER_GENERATION_ATTEMPTS = 8;

    private final AccountRepository accounts;
    private final AccountNumberGenerator numbers;
    private final ManageCustomersUseCase customers;
    private final Clock clock;

    @Autowired
    public AccountService(
            AccountRepository accounts, AccountNumberGenerator numbers, ManageCustomersUseCase customers) {
        this(accounts, numbers, customers, Clock.systemDefaultZone());
    }

    public AccountService(
            AccountRepository accounts, AccountNumberGenerator numbers, ManageCustomersUseCase customers, Clock clock) {
        this.accounts = accounts;
        this.numbers = numbers;
        this.customers = customers;
        this.clock = clock;
    }

    @Override
    public Account create(AccountCommand command) {
        customers.get(command.customerId());
        for (int attempt = 0; attempt < NUMBER_GENERATION_ATTEMPTS; attempt++) {
            String number = numbers.next(command.type());
            if (accounts.existsByNumber(number)) {
                continue;
            }
            try {
                return accounts.save(Account.create(command.customerId(), command.type(), number, command.gmfExempt(), clock));
            } catch (AccountNumberAlreadyExistsException collision) {
                // The unique database constraint is the concurrency boundary; retry a fresh number.
            }
        }
        throw new AccountNumberAlreadyExistsException();
    }

    @Override
    @Transactional(readOnly = true)
    public Account get(UUID id) {
        return accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> list() {
        return accounts.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Account> listByCustomer(UUID customerId) {
        customers.get(customerId);
        return accounts.findByCustomerId(customerId);
    }

    @Override
    public Account updateGmfExempt(UUID id, boolean gmfExempt) {
        Account account = lockAccount(id);
        account.updateGmfExempt(gmfExempt, clock);
        return accounts.saveAdministrative(account);
    }

    @Override
    public Account activate(UUID id) {
        Account account = lockAccount(id);
        account.activate(clock);
        return accounts.saveAdministrative(account);
    }

    @Override
    public Account inactivate(UUID id) {
        Account account = lockAccount(id);
        account.inactivate(clock);
        return accounts.saveAdministrative(account);
    }

    @Override
    public Account cancel(UUID id) {
        Account account = lockAccount(id);
        account.cancel(clock);
        return accounts.saveAdministrative(account);
    }

    private Account lockAccount(UUID id) {
        return accounts.findByIdForUpdate(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
