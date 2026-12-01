package com.trinity.bankingcore.customer.application.port.in;

import com.trinity.bankingcore.customer.domain.Customer;
import java.util.List;
import java.util.UUID;

public interface ManageCustomersUseCase {

    Customer create(CustomerCommand command);

    Customer get(UUID id);

    List<Customer> list();

    Customer update(UUID id, CustomerCommand command);

    void delete(UUID id);
}
