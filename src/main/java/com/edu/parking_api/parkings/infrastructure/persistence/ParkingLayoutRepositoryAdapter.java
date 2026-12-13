package com.edu.parking_api.parkings.infrastructure.persistence;

import com.edu.parking_api.parkings.domain.model.ParkingLayout;
import com.edu.parking_api.parkings.domain.repository.ParkingLayoutRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class ParkingLayoutRepositoryAdapter implements ParkingLayoutRepository {

    private final ParkingLayoutJpaRepository jpaRepository;

    public ParkingLayoutRepositoryAdapter(ParkingLayoutJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<ParkingLayout> findByParkingId(UUID parkingId) {
        return jpaRepository.findById(parkingId).map(ParkingLayoutRepositoryAdapter::toDomain);
    }

    @Override
    public ParkingLayout save(ParkingLayout layout) {
        ParkingLayoutJpaEntity entity = jpaRepository.findById(layout.parkingId())
                .orElseGet(ParkingLayoutJpaEntity::new);
        entity.setParkingId(layout.parkingId());
        entity.setSchemaVersion(layout.schemaVersion());
        entity.setLayout(layout.layoutJson());
        ParkingLayoutJpaEntity saved = jpaRepository.saveAndFlush(entity);
        return toDomain(saved);
    }

    private static ParkingLayout toDomain(ParkingLayoutJpaEntity entity) {
        return new ParkingLayout(
                entity.getParkingId(),
                entity.getSchemaVersion(),
                entity.getLayout(),
                entity.getUpdatedAt()
        );
    }
}
