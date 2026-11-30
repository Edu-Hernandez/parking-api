package com.edu.parking_api.vehicles.application;

import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.domain.exception.DuplicateLicensePlateException;
import com.edu.parking_api.vehicles.domain.exception.VehicleNotFoundException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Alta y consulta de vehículos de clientes de mostrador. No autoriza: quien lo usa ya comprobó
 * el permiso del actor en la empresa y que el cliente pertenece a ella.
 */
@Component
public class CustomerVehicleRegistry {

    private final VehicleRepository vehicleRepository;

    public CustomerVehicleRegistry(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    public Vehicle register(UUID companyId, UUID customerId, RegisterVehicleCommand command) {
        // Se valida y normaliza la matrícula antes de consultar la unicidad.
        Vehicle vehicle = Vehicle.registerForCustomer(
                customerId,
                companyId,
                command.licensePlate(),
                command.vehicleType(),
                command.brand(),
                command.model(),
                command.color()
        );
        if (vehicleRepository.findByCompanyIdAndCustomerOwnedLicensePlate(companyId, vehicle.getLicensePlate())
                .isPresent()) {
            throw new DuplicateLicensePlateException();
        }
        return vehicleRepository.save(vehicle);
    }

    public Vehicle getOfCustomer(UUID vehicleId, UUID customerId) {
        return vehicleRepository.findByIdAndCustomerId(vehicleId, customerId)
                .orElseThrow(VehicleNotFoundException::new);
    }

    public List<Vehicle> listOfCustomer(UUID customerId) {
        return vehicleRepository.findByCustomerId(customerId);
    }
}
