package com.edu.parking_api.reservations.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface ReservationJpaRepository
        extends JpaRepository<ReservationJpaEntity, UUID>, JpaSpecificationExecutor<ReservationJpaEntity> {

    Optional<ReservationJpaEntity> findByIdAndUserId(UUID id, UUID userId);
}
