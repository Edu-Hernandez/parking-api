package com.edu.parking_api.vehicles.domain.exception;

import com.edu.parking_api.exception.BusinessException;

public class VehicleInUseException extends BusinessException {

    public VehicleInUseException() {
        super("El vehículo tiene reservas registradas y no puede eliminarse");
    }
}
