package com.edu.parking_api.spaces.domain.exception;

import com.edu.parking_api.exception.ResourceNotFoundException;

public class ParkingSpaceNotFoundException extends ResourceNotFoundException {

    public ParkingSpaceNotFoundException() {
        super("El espacio no existe");
    }
}
