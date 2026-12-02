package com.trinity.bankingcore.customer.application.port.out;

import java.util.UUID;

/** Query used by Customer without coupling it to the account persistence adapter. */
public interface CustomerAccountReferenceChecker {

    boolean hasAccountsFor(UUID customerId);
}
