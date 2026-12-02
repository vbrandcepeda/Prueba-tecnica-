package com.trinity.bankingcore.account.application.port.out;

import com.trinity.bankingcore.account.domain.Account;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository {

    Account save(Account account);

    Account saveAdministrative(Account account);

    Account saveBalances(Account account);

    Optional<Account> findById(UUID id);

    Optional<Account> findByIdForUpdate(UUID id);

    List<Account> findByCustomerId(UUID customerId);

    List<Account> findAll();

    boolean existsByNumber(String number);

    boolean existsByCustomerId(UUID customerId);
}
