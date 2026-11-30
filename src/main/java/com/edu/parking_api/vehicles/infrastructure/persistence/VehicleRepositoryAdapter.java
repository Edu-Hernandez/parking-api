package com.edu.parking_api.vehicles.infrastructure.persistence;

import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VehicleRepositoryAdapter implements VehicleRepository {

    private final VehicleJpaRepository vehicleJpaRepository;

    public VehicleRepositoryAdapter(VehicleJpaRepository vehicleJpaRepository) {
        this.vehicleJpaRepository = vehicleJpaRepository;
    }

    @Override
    public Vehicle save(Vehicle vehicle) {
        VehicleJpaEntity saved = vehicleJpaRepository.save(VehiclePersistenceMapper.toJpaEntity(vehicle));
        return VehiclePersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<Vehicle> findByIdAndUserId(UUID id, UUID userId) {
        return vehicleJpaRepository.findByIdAndUserId(id, userId).map(VehiclePersistenceMapper::toDomain);
    }

    @Override
    public List<Vehicle> findByUserId(UUID userId) {
        return vehicleJpaRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(VehiclePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public boolean existsByUserOwnedLicensePlate(String licensePlate) {
        return vehicleJpaRepository.existsByLicensePlateIgnoreCaseAndUserIdIsNotNull(licensePlate);
    }

    @Override
    public boolean existsByUserOwnedLicensePlateAndIdNot(String licensePlate, UUID id) {
        return vehicleJpaRepository.existsByLicensePlateIgnoreCaseAndUserIdIsNotNullAndIdNot(licensePlate, id);
    }

    @Override
    public Optional<Vehicle> findByIdAndCustomerId(UUID id, UUID customerId) {
        return vehicleJpaRepository.findByIdAndCustomerId(id, customerId).map(VehiclePersistenceMapper::toDomain);
    }

    @Override
    public List<Vehicle> findByCustomerId(UUID customerId) {
        return vehicleJpaRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(VehiclePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Vehicle> findByCustomerIdIn(Collection<UUID> customerIds) {
        if (customerIds.isEmpty()) {
            return List.of();
        }
        return vehicleJpaRepository.findByCustomerIdIn(customerIds).stream()
                .map(VehiclePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Vehicle> findByCompanyIdAndCustomerOwnedLicensePlate(UUID companyId, String licensePlate) {
        return vehicleJpaRepository
                .findByCompanyIdAndLicensePlateIgnoreCaseAndCustomerIdIsNotNull(companyId, licensePlate)
                .map(VehiclePersistenceMapper::toDomain);
    }

    @Override
    public void deleteById(UUID id) {
        vehicleJpaRepository.deleteById(id);
    }
}
