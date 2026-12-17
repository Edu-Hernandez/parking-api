package com.edu.parking_api.spaces.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ParkingSpaceJpaRepository
        extends JpaRepository<ParkingSpaceJpaEntity, UUID>, JpaSpecificationExecutor<ParkingSpaceJpaEntity> {

    Optional<ParkingSpaceJpaEntity> findByIdAndParkingId(UUID id, UUID parkingId);

    boolean existsByParkingIdAndCode(UUID parkingId, String code);

    boolean existsByParkingIdAndCodeAndIdNot(UUID parkingId, String code, UUID id);

    @Query("SELECT s.code FROM ParkingSpaceJpaEntity s WHERE s.parkingId = :parkingId AND s.code IN :codes")
    Set<String> findCodesByParkingIdAndCodeIn(
            @Param("parkingId") UUID parkingId,
            @Param("codes") Collection<String> codes);
}
