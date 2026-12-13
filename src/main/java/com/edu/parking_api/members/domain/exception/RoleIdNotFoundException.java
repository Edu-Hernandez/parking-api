package com.edu.parking_api.members.domain.exception;

import com.edu.parking_api.exception.ResourceNotFoundException;

public class RoleIdNotFoundException extends ResourceNotFoundException {

    public RoleIdNotFoundException() {
        super("El rol no existe");
    }
}
