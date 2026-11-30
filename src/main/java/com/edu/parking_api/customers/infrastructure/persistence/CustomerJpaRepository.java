package com.edu.parking_api.customers.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerJpaRepository extends JpaRepository<CustomerJpaEntity, UUID> {

    Optional<CustomerJpaEntity> findByIdAndCompanyId(UUID id, UUID companyId);

    List<CustomerJpaEntity> findByIdInAndCompanyId(Collection<UUID> ids, UUID companyId);

    Optional<CustomerJpaEntity> findByCompanyIdAndDocumentTypeAndDocumentNumber(
            UUID companyId, String documentType, String documentNumber);

    Page<CustomerJpaEntity> findByCompanyId(UUID companyId, Pageable pageable);
}
