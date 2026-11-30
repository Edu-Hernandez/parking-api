package com.edu.parking_api.customers.infrastructure.persistence;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CustomerRepositoryAdapter implements CustomerRepository {

    private static final Sort BY_NAME = Sort.by("lastName", "firstName", "id");

    private final CustomerJpaRepository customerJpaRepository;

    public CustomerRepositoryAdapter(CustomerJpaRepository customerJpaRepository) {
        this.customerJpaRepository = customerJpaRepository;
    }

    @Override
    public Customer save(Customer customer) {
        CustomerJpaEntity saved = customerJpaRepository.save(CustomerPersistenceMapper.toJpaEntity(customer));
        return CustomerPersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<Customer> findByIdAndCompanyId(UUID id, UUID companyId) {
        return customerJpaRepository.findByIdAndCompanyId(id, companyId).map(CustomerPersistenceMapper::toDomain);
    }

    @Override
    public List<Customer> findAllByIdAndCompanyId(Collection<UUID> ids, UUID companyId) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return customerJpaRepository.findByIdInAndCompanyId(ids, companyId).stream()
                .map(CustomerPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Customer> findByCompanyIdAndDocument(
            UUID companyId, DocumentType documentType, String documentNumber) {
        return customerJpaRepository
                .findByCompanyIdAndDocumentTypeAndDocumentNumber(companyId, documentType.name(), documentNumber)
                .map(CustomerPersistenceMapper::toDomain);
    }

    @Override
    public PageResult<Customer> findByCompanyId(UUID companyId, int page, int size) {
        Page<CustomerJpaEntity> result =
                customerJpaRepository.findByCompanyId(companyId, PageRequest.of(page, size, BY_NAME));
        return new PageResult<>(
                result.getContent().stream().map(CustomerPersistenceMapper::toDomain).toList(),
                page,
                size,
                result.getTotalElements()
        );
    }
}
