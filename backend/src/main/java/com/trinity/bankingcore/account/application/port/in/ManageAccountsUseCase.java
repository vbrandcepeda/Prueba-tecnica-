package com.trinity.bankingcore.account.application.port.in;

import com.trinity.bankingcore.account.domain.Account;
import java.util.List;
import java.util.UUID;

public interface ManageAccountsUseCase {
    List<Account> list();

    Account create(AccountCommand command);

    Account get(UUID id);

    List<Account> listByCustomer(UUID customerId);

    Account updateGmfExempt(UUID id, boolean gmfExempt);

    Account activate(UUID id);

    Account inactivate(UUID id);

    Account cancel(UUID id);
}
