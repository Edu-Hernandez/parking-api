package com.edu.parking_api.vehicles.application;

import com.edu.parking_api.vehicles.domain.exception.VehicleInUseException;
import com.edu.parking_api.vehicles.domain.exception.VehicleNotFoundException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import com.edu.parking_api.vehicles.domain.repository.VehicleUsageChecker;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DeleteVehicleUseCase {

    private final VehicleRepository vehicleRepository;
    private final VehicleUsageChecker usageChecker;

    public DeleteVehicleUseCase(VehicleRepository vehicleRepository, VehicleUsageChecker usageChecker) {
        this.vehicleRepository = vehicleRepository;
        this.usageChecker = usageChecker;
    }

    /**
     * Borra un vehículo propio solo si ninguna reserva lo referencia. Las reservas históricas
     * se conservan: con una sola reserva, cualquiera sea su estado, el vehículo no se elimina.
     */
    public void execute(UUID actorId, UUID vehicleId) {
        Vehicle vehicle = vehicleRepository.findByIdAndUserId(vehicleId, actorId)
                .orElseThrow(VehicleNotFoundException::new);
        if (usageChecker.isReferencedByReservations(vehicle.getId())) {
            throw new VehicleInUseException();
        }
        vehicleRepository.deleteById(vehicle.getId());
    }
}
