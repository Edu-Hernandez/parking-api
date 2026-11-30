package com.edu.parking_api.customers.presentation.dto;

import com.edu.parking_api.vehicles.presentation.dto.VehicleRequest;
import jakarta.validation.Valid;

/** Alta de un cliente con su primer vehículo opcional. */
public class RegisterCustomerRequest extends CustomerRequest {

    @Valid
    private VehicleRequest vehicle;

    public VehicleRequest getVehicle() {
        return vehicle;
    }

    public void setVehicle(VehicleRequest vehicle) {
        this.vehicle = vehicle;
    }
}
