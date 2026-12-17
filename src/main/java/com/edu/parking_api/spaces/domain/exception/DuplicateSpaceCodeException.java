package com.edu.parking_api.spaces.domain.exception;

import com.edu.parking_api.exception.BusinessException;

public class DuplicateSpaceCodeException extends BusinessException {

    public DuplicateSpaceCodeException() {
        super("Ya existe un espacio con ese código en el estacionamiento");
    }

    public DuplicateSpaceCodeException(String message) {
        super(message);
    }
}
