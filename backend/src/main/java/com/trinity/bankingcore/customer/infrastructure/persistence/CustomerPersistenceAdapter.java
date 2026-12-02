package com.trinity.bankingcore.customer.infrastructure.persistence;

import com.trinity.bankingcore.customer.application.port.out.CustomerRepository;
import com.trinity.bankingcore.customer.domain.Customer;
import com.trinity.bankingcore.customer.domain.CustomerAlreadyExistsException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
class CustomerPersistenceAdapter implements CustomerRepository {

    private final SpringDataCustomerRepository repository;

    CustomerPersistenceAdapter(SpringDataCustomerRepository repository) {
        this.repository = repository;
    }

    @Override
    public Customer save(Customer customer) {
        try {
            return repository.saveAndFlush(CustomerEntity.from(customer)).toDomain();
        } catch (DataIntegrityViolationException exception) {
            throw new CustomerAlreadyExistsException();
        }
    }

    @Override
    public Optional<Customer> findById(UUID id) {
        return repository.findById(id).map(CustomerEntity::toDomain);
    }

    @Override
    public List<Customer> findAll() {
        return repository.findAllByOrderByCreatedAtAsc().stream()
                .map(CustomerEntity::toDomain)
                .toList();
    }

    @Override
    public boolean existsByIdentification(String type, String number, UUID excludingId) {
        if (excludingId == null) {
            return repository.existsByIdentificationTypeAndIdentificationNumber(type, number);
        }
        return repository.existsByIdentificationTypeAndIdentificationNumberAndIdNot(type, number, excludingId);
    }

    @Override
    public void delete(Customer customer) {
        repository.deleteById(customer.getId());
    }
}
