package com.trinity.bankingcore.customer.application.port.out;

import com.trinity.bankingcore.customer.domain.Customer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {

    Customer save(Customer customer);

    Optional<Customer> findById(UUID id);

    List<Customer> findAll();

    boolean existsByIdentification(String type, String number, UUID excludingId);

    void delete(Customer customer);
}
