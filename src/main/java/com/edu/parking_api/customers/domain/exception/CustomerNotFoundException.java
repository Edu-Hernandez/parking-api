package com.edu.parking_api.customers.domain.exception;

import com.edu.parking_api.exception.ResourceNotFoundException;

public class CustomerNotFoundException extends ResourceNotFoundException {

    public CustomerNotFoundException() {
        super("El cliente no existe");
    }
}
