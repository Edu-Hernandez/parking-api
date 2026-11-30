package com.edu.parking_api.parkings.domain.exception;

import com.edu.parking_api.exception.BusinessException;

public class ParkingNotActiveException extends BusinessException {

    public ParkingNotActiveException() {
        super("El estacionamiento no está activo");
    }
}
