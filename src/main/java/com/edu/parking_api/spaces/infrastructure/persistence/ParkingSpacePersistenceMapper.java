package com.edu.parking_api.spaces.infrastructure.persistence;

import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;

final class ParkingSpacePersistenceMapper {

    private ParkingSpacePersistenceMapper() {}

    static ParkingSpaceJpaEntity toJpaEntity(ParkingSpace space) {
        ParkingSpaceJpaEntity entity = new ParkingSpaceJpaEntity();
        entity.setId(space.getId());
        entity.setParkingId(space.getParkingId());
        entity.setCode(space.getCode());
        entity.setDescription(space.getDescription());
        entity.setSpaceType(space.getSpaceType().name());
        entity.setHourlyRate(space.getHourlyRate());
        entity.setDailyRate(space.getDailyRate());
        entity.setStatus(space.getStatus().name());
        entity.setCreatedAt(space.getCreatedAt());
        entity.setUpdatedAt(space.getUpdatedAt());
        return entity;
    }

    static ParkingSpace toDomain(ParkingSpaceJpaEntity entity) {
        return ParkingSpace.reconstitute(
                entity.getId(),
                entity.getParkingId(),
                entity.getCode(),
                entity.getDescription(),
                SpaceType.valueOf(entity.getSpaceType()),
                entity.getHourlyRate(),
                entity.getDailyRate(),
                SpaceStatus.valueOf(entity.getStatus()),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
