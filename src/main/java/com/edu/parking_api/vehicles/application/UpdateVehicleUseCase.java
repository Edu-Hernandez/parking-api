package com.edu.parking_api.vehicles.application;

import com.edu.parking_api.vehicles.application.dto.UpdateVehicleCommand;
import com.edu.parking_api.vehicles.domain.exception.DuplicateLicensePlateException;
import com.edu.parking_api.vehicles.domain.exception.VehicleNotFoundException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UpdateVehicleUseCase {

    private final VehicleRepository vehicleRepository;

    public UpdateVehicleUseCase(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    public Vehicle execute(UUID actorId, UpdateVehicleCommand command) {
        // Un vehículo ajeno no se encuentra, así que tampoco se puede modificar.
        Vehicle vehicle = vehicleRepository.findByIdAndUserId(command.vehicleId(), actorId)
                .orElseThrow(VehicleNotFoundException::new);

        vehicle.updateDetails(
                command.licensePlate(),
                command.vehicleType(),
                command.brand(),
                command.model(),
                command.color()
        );
        if (vehicleRepository.existsByUserOwnedLicensePlateAndIdNot(vehicle.getLicensePlate(), vehicle.getId())) {
            throw new DuplicateLicensePlateException();
        }
        return vehicleRepository.save(vehicle);
    }
}
