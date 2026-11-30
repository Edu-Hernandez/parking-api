package com.edu.parking_api.vehicles.domain.exception;

import com.edu.parking_api.exception.BusinessException;

public class DuplicateLicensePlateException extends BusinessException {

    public DuplicateLicensePlateException() {
        super("Ya existe un vehículo registrado con esa matrícula");
    }
}
