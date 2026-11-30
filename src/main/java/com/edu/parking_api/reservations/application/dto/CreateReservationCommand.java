package com.edu.parking_api.reservations.application.dto;

import com.edu.parking_api.reservations.domain.model.ReservationType;

import java.time.Instant;
import java.util.UUID;

/** Reserva de autoservicio. El cliente es siempre el usuario autenticado y el total lo calcula el servidor. */
public record CreateReservationCommand(
        UUID parkingId,
        UUID spaceId,
        UUID vehicleId,
        ReservationType type,
        Instant startAt,
        Instant endAt
) {}
