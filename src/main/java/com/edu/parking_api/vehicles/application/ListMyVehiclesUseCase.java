package com.edu.parking_api.vehicles.application;

import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ListMyVehiclesUseCase {

    private final VehicleRepository vehicleRepository;

    public ListMyVehiclesUseCase(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    public List<Vehicle> execute(UUID actorId) {
        return vehicleRepository.findByUserId(actorId);
    }
}
