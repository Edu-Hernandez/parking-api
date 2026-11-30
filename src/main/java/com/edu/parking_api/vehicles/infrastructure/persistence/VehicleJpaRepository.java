package com.edu.parking_api.vehicles.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleJpaRepository extends JpaRepository<VehicleJpaEntity, UUID> {

    Optional<VehicleJpaEntity> findByIdAndUserId(UUID id, UUID userId);

    List<VehicleJpaEntity> findByUserIdOrderByCreatedAtDesc(UUID userId);

    // La base compara LOWER(license_plate); la matrícula ya se guarda en mayúsculas.
    boolean existsByLicensePlateIgnoreCaseAndUserIdIsNotNull(String licensePlate);

    boolean existsByLicensePlateIgnoreCaseAndUserIdIsNotNullAndIdNot(String licensePlate, UUID id);

    Optional<VehicleJpaEntity> findByIdAndCustomerId(UUID id, UUID customerId);

    List<VehicleJpaEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    List<VehicleJpaEntity> findByCustomerIdIn(Collection<UUID> customerIds);

    Optional<VehicleJpaEntity> findByCompanyIdAndLicensePlateIgnoreCaseAndCustomerIdIsNotNull(
            UUID companyId, String licensePlate);
}
