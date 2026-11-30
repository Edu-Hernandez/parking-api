package com.edu.parking_api.vehicles.application.dto;

import com.edu.parking_api.vehicles.domain.model.VehicleType;

public record RegisterVehicleCommand(
        String licensePlate,
        VehicleType vehicleType,
        String brand,
        String model,
        String color
) {}
