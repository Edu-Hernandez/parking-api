package com.edu.parking_api.customers.infrastructure.persistence;

import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;

final class CustomerPersistenceMapper {

    private CustomerPersistenceMapper() {}

    static CustomerJpaEntity toJpaEntity(Customer customer) {
        CustomerJpaEntity entity = new CustomerJpaEntity();
        entity.setId(customer.getId());
        entity.setCompanyId(customer.getCompanyId());
        entity.setDocumentType(customer.getDocumentType().name());
        entity.setDocumentNumber(customer.getDocumentNumber());
        entity.setFirstName(customer.getFirstName());
        entity.setLastName(customer.getLastName());
        entity.setPhone(customer.getPhone());
        entity.setEmail(customer.getEmail());
        entity.setCreatedAt(customer.getCreatedAt());
        entity.setUpdatedAt(customer.getUpdatedAt());
        return entity;
    }

    static Customer toDomain(CustomerJpaEntity entity) {
        return Customer.reconstitute(
                entity.getId(),
                entity.getCompanyId(),
                DocumentType.valueOf(entity.getDocumentType()),
                entity.getDocumentNumber(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.getPhone(),
                entity.getEmail(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
