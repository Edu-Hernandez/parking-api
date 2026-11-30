package com.edu.parking_api.vehicles.application.dto;

import com.edu.parking_api.vehicles.domain.model.VehicleType;

import java.util.UUID;

public record UpdateVehicleCommand(
        UUID vehicleId,
        String licensePlate,
        VehicleType vehicleType,
        String brand,
        String model,
        String color
) {}
