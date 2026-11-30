package com.edu.parking_api.vehicles.domain.repository;

import com.edu.parking_api.vehicles.domain.model.Vehicle;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VehicleRepository {

    Vehicle save(Vehicle vehicle);

    // Un vehículo de otro usuario no se encuentra: el dueño es parte de la búsqueda.
    Optional<Vehicle> findByIdAndUserId(UUID id, UUID userId);

    // Orden: el más reciente primero.
    List<Vehicle> findByUserId(UUID userId);

    // La matrícula llega ya normalizada. La unicidad entre vehículos de usuarios es global.
    boolean existsByUserOwnedLicensePlate(String licensePlate);

    boolean existsByUserOwnedLicensePlateAndIdNot(String licensePlate, UUID id);

    // Vehículos de clientes de mostrador. Un vehículo de otro cliente no se encuentra.
    Optional<Vehicle> findByIdAndCustomerId(UUID id, UUID customerId);

    List<Vehicle> findByCustomerId(UUID customerId);

    // Lectura en lote para listar clientes sin una consulta por cada uno.
    List<Vehicle> findByCustomerIdIn(Collection<UUID> customerIds);

    // La matrícula llega normalizada. La unicidad entre vehículos de clientes es por empresa.
    Optional<Vehicle> findByCompanyIdAndCustomerOwnedLicensePlate(UUID companyId, String licensePlate);

    void deleteById(UUID id);
}
