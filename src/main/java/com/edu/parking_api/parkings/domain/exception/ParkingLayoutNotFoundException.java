package com.edu.parking_api.parkings.domain.exception;

import com.edu.parking_api.exception.ResourceNotFoundException;

public class ParkingLayoutNotFoundException extends ResourceNotFoundException {

    public ParkingLayoutNotFoundException() {
        super("El estacionamiento aún no tiene un plano guardado");
    }
}
