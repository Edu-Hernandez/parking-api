package com.edu.parking_api.customers.application.dto;

import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;

import java.util.UUID;

/** Alta de un cliente; el vehículo es opcional (null) y, si viene, se registra en la misma operación. */
public record RegisterCustomerCommand(
        UUID companyId,
        CustomerData customer,
        RegisterVehicleCommand vehicle
) {}
