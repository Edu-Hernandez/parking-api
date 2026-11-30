package com.edu.parking_api.spaces.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface ParkingSpaceJpaRepository
        extends JpaRepository<ParkingSpaceJpaEntity, UUID>, JpaSpecificationExecutor<ParkingSpaceJpaEntity> {

    Optional<ParkingSpaceJpaEntity> findByIdAndParkingId(UUID id, UUID parkingId);

    boolean existsByParkingIdAndCode(UUID parkingId, String code);

    boolean existsByParkingIdAndCodeAndIdNot(UUID parkingId, String code, UUID id);
}
