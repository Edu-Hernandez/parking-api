package com.edu.parking_api.reservations.domain.repository;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Filtros opcionales (null no filtra) para listar reservas. {@code from} y {@code to} acotan por solape:
 * se listan las reservas que tienen algún instante dentro de {@code [from, to)}.
 */
public record ReservationFilter(ReservationStatus status, UUID parkingId, Instant from, Instant to) {

    public ReservationFilter {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new InvalidInputException("El inicio del rango debe ser anterior a su fin");
        }
    }

    public static ReservationFilter none() {
        return new ReservationFilter(null, null, null, null);
    }
}
