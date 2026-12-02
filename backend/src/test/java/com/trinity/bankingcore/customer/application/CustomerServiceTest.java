package com.trinity.bankingcore.customer.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.trinity.bankingcore.customer.application.port.in.CustomerCommand;
import com.trinity.bankingcore.customer.application.port.out.CustomerRepository;
import com.trinity.bankingcore.customer.application.port.out.CustomerAccountReferenceChecker;
import com.trinity.bankingcore.customer.domain.Customer;
import com.trinity.bankingcore.customer.domain.CustomerAlreadyExistsException;
import com.trinity.bankingcore.customer.domain.CustomerHasAccountsException;
import com.trinity.bankingcore.customer.domain.CustomerNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomerServiceTest {

    private final InMemoryCustomerRepository repository = new InMemoryCustomerRepository();
    private final CustomerService service = new CustomerService(
            repository, Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void createsUpdatesListsAndDeletesCustomers() {
        Customer created = service.create(command("123", "Ana Maria"));
        Customer updated = service.update(created.getId(), command("123", "Beatriz"));

        assertEquals(1, service.list().size());
        assertEquals("Beatriz", updated.getFirstNames());
        assertEquals(created.getId(), service.get(created.getId()).getId());

        service.delete(created.getId());

        assertEquals(0, service.list().size());
        assertThrows(CustomerNotFoundException.class, () -> service.get(created.getId()));
    }

    @Test
    void rejectsDuplicateIdentification() {
        service.create(command("123", "Ana Maria"));

        assertThrows(CustomerAlreadyExistsException.class, () -> service.create(command("123", "Beatriz")));
    }

    @Test
    void rejectsUpdatingToAnotherCustomersIdentification() {
        Customer first = service.create(command("123", "Ana Maria"));
        Customer second = service.create(command("456", "Beatriz"));

        assertThrows(
                CustomerAlreadyExistsException.class,
                () -> service.update(second.getId(), command("123", "Beatriz")));
    }

    @Test
    void reportsMissingCustomerOnUpdateAndDelete() {
        UUID missingId = UUID.randomUUID();

        assertThrows(CustomerNotFoundException.class, () -> service.update(missingId, command("123", "Ana Maria")));
        assertThrows(CustomerNotFoundException.class, () -> service.delete(missingId));
    }

    @Test
    void refusesToDeleteCustomerWithLinkedAccounts() {
        CustomerAccountReferenceChecker linkedAccounts = customerId -> true;
        CustomerService serviceWithAccounts = new CustomerService(
                repository, linkedAccounts, Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC));
        Customer customer = serviceWithAccounts.create(command("123", "Ana Maria"));

        assertThrows(CustomerHasAccountsException.class, () -> serviceWithAccounts.delete(customer.getId()));
    }

    private CustomerCommand command(String number, String firstNames) {
        return new CustomerCommand("CC", number, firstNames, "Lopez", null, LocalDate.of(1990, 1, 1));
    }

    private static class InMemoryCustomerRepository implements CustomerRepository {

        private final List<Customer> values = new ArrayList<>();

        @Override
        public Customer save(Customer customer) {
            values.removeIf(value -> value.getId().equals(customer.getId()));
            values.add(customer);
            return customer;
        }

        @Override
        public Optional<Customer> findById(UUID id) {
            return values.stream().filter(value -> value.getId().equals(id)).findFirst();
        }

        @Override
        public List<Customer> findAll() {
            return List.copyOf(values);
        }

        @Override
        public boolean existsByIdentification(String type, String number, UUID excludingId) {
            return values.stream().anyMatch(value ->
                    value.getIdentificationType().equals(type)
                            && value.getIdentificationNumber().equals(number)
                            && !value.getId().equals(excludingId));
        }

        @Override
        public void delete(Customer customer) {
            values.removeIf(value -> value.getId().equals(customer.getId()));
        }
    }
}
