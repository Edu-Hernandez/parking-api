package com.edu.parking_api.reservations.domain.exception;

import com.edu.parking_api.exception.BusinessException;

/** La plaza no se puede reservar en el intervalo pedido: otra reserva la ocupa o no está habilitada. */
public class SpaceNotAvailableException extends BusinessException {

    public SpaceNotAvailableException() {
        super("La plaza ya está reservada en ese horario");
    }

    public SpaceNotAvailableException(String message) {
        super(message);
    }
}
