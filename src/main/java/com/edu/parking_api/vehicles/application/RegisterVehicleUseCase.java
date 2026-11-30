package com.edu.parking_api.vehicles.application;

import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.domain.exception.DuplicateLicensePlateException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class RegisterVehicleUseCase {

    private final VehicleRepository vehicleRepository;

    public RegisterVehicleUseCase(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    /** El vehículo siempre queda asociado al usuario autenticado; el dueño nunca viene en el cuerpo. */
    public Vehicle execute(UUID actorId, RegisterVehicleCommand command) {
        // Se valida y normaliza la matrícula antes de consultar la unicidad.
        Vehicle vehicle = Vehicle.register(
                actorId,
                command.licensePlate(),
                command.vehicleType(),
                command.brand(),
                command.model(),
                command.color()
        );
        if (vehicleRepository.existsByUserOwnedLicensePlate(vehicle.getLicensePlate())) {
            throw new DuplicateLicensePlateException();
        }
        return vehicleRepository.save(vehicle);
    }
}
