package com.trinity.bankingcore.customer.application;

import com.trinity.bankingcore.customer.application.port.in.CustomerCommand;
import com.trinity.bankingcore.customer.application.port.in.ManageCustomersUseCase;
import com.trinity.bankingcore.customer.application.port.out.CustomerRepository;
import com.trinity.bankingcore.customer.application.port.out.CustomerAccountReferenceChecker;
import com.trinity.bankingcore.customer.domain.Customer;
import com.trinity.bankingcore.customer.domain.CustomerAlreadyExistsException;
import com.trinity.bankingcore.customer.domain.CustomerHasAccountsException;
import com.trinity.bankingcore.customer.domain.CustomerNotFoundException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerService implements ManageCustomersUseCase {

    private final CustomerRepository customers;
    private final CustomerAccountReferenceChecker accountReferences;
    private final Clock clock;

    @Autowired
    public CustomerService(CustomerRepository customers, CustomerAccountReferenceChecker accountReferences) {
        this(customers, accountReferences, Clock.systemDefaultZone());
    }

    public CustomerService(CustomerRepository customers, Clock clock) {
        this(customers, customerId -> false, clock);
    }

    public CustomerService(CustomerRepository customers, CustomerAccountReferenceChecker accountReferences, Clock clock) {
        this.customers = customers;
        this.accountReferences = accountReferences;
        this.clock = clock;
    }

    @Override
    public Customer create(CustomerCommand command) {
        Customer customer = Customer.create(
                command.identificationType(),
                command.identificationNumber(),
                command.firstNames(),
                command.lastName(),
                command.email(),
                command.birthDate(),
                clock);
        ensureIdentificationIsAvailable(customer, null);
        return customers.save(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public Customer get(UUID id) {
        return customers.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Customer> list() {
        return customers.findAll();
    }

    @Override
    public Customer update(UUID id, CustomerCommand command) {
        Customer customer = get(id);
        customer.update(
                command.identificationType(),
                command.identificationNumber(),
                command.firstNames(),
                command.lastName(),
                command.email(),
                command.birthDate(),
                clock);
        ensureIdentificationIsAvailable(customer, id);
        return customers.save(customer);
    }

    @Override
    public void delete(UUID id) {
        Customer customer = get(id);
        if (accountReferences.hasAccountsFor(id)) {
            throw new CustomerHasAccountsException(id);
        }
        customers.delete(customer);
    }

    private void ensureIdentificationIsAvailable(Customer customer, UUID excludingId) {
        if (customers.existsByIdentification(
                customer.getIdentificationType(), customer.getIdentificationNumber(), excludingId)) {
            throw new CustomerAlreadyExistsException();
        }
    }
}
