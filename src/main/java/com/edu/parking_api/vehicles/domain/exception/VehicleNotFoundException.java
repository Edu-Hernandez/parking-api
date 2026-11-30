package com.edu.parking_api.vehicles.domain.exception;

import com.edu.parking_api.exception.ResourceNotFoundException;

/**
 * También se lanza cuando el vehículo existe pero es de otro usuario: no se revela su existencia.
 */
public class VehicleNotFoundException extends ResourceNotFoundException {

    public VehicleNotFoundException() {
        super("El vehículo no existe");
    }
}
