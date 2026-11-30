package com.edu.parking_api.vehicles.application;

import com.edu.parking_api.vehicles.domain.exception.VehicleNotFoundException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetVehicleUseCase {

    private final VehicleRepository vehicleRepository;

    public GetVehicleUseCase(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    /** Solo vehículos propios: uno ajeno responde igual que uno inexistente. */
    public Vehicle execute(UUID actorId, UUID vehicleId) {
        return vehicleRepository.findByIdAndUserId(vehicleId, actorId)
                .orElseThrow(VehicleNotFoundException::new);
    }
}
