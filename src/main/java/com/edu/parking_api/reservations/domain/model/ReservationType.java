package com.edu.parking_api.reservations.domain.model;

/**
 * Cómo se cobra la reserva: por hora (con paquete nocturno si el estacionamiento lo tiene) o por día.
 */
public enum ReservationType {
    HOURLY,
    DAILY
}
