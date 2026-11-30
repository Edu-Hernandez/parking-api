package com.edu.parking_api.reservations.domain.exception;

import com.edu.parking_api.exception.BusinessException;

/** La operación no es válida para el estado actual de la reserva o para el momento en que se pide. */
public class InvalidReservationStateException extends BusinessException {

    public InvalidReservationStateException(String message) {
        super(message);
    }
}
