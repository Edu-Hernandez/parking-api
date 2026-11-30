package com.edu.parking_api.reservations.domain.exception;

import com.edu.parking_api.exception.BusinessException;
import com.edu.parking_api.schedules.domain.model.NotOperatingReason;

/** El estacionamiento no opera de forma continua durante todo el intervalo de la reserva. */
public class ParkingNotOperatingException extends BusinessException {

    private final NotOperatingReason reason;

    public ParkingNotOperatingException(NotOperatingReason reason) {
        super("El estacionamiento no opera durante todo el horario pedido (" + reason + ")");
        this.reason = reason;
    }

    public NotOperatingReason getReason() {
        return reason;
    }
}
