package com.edu.parking_api.vehicles.infrastructure.persistence;

import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;

final class VehiclePersistenceMapper {

    private VehiclePersistenceMapper() {}

    static VehicleJpaEntity toJpaEntity(Vehicle vehicle) {
        VehicleJpaEntity entity = new VehicleJpaEntity();
        entity.setId(vehicle.getId());
        entity.setUserId(vehicle.getUserId());
        entity.setCustomerId(vehicle.getCustomerId());
        entity.setCompanyId(vehicle.getCompanyId());
        entity.setLicensePlate(vehicle.getLicensePlate());
        entity.setVehicleType(vehicle.getVehicleType().name());
        entity.setBrand(vehicle.getBrand());
        entity.setModel(vehicle.getModel());
        entity.setColor(vehicle.getColor());
        entity.setCreatedAt(vehicle.getCreatedAt());
        return entity;
    }

    static Vehicle toDomain(VehicleJpaEntity entity) {
        return Vehicle.reconstitute(
                entity.getId(),
                entity.getUserId(),
                entity.getCustomerId(),
                entity.getCompanyId(),
                entity.getLicensePlate(),
                VehicleType.valueOf(entity.getVehicleType()),
                entity.getBrand(),
                entity.getModel(),
                entity.getColor(),
                entity.getCreatedAt()
        );
    }
}
