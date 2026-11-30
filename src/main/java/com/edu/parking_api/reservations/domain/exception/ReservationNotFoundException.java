package com.edu.parking_api.reservations.domain.exception;

import com.edu.parking_api.exception.ResourceNotFoundException;

public class ReservationNotFoundException extends ResourceNotFoundException {

    public ReservationNotFoundException() {
        super("La reserva no existe");
    }
}
