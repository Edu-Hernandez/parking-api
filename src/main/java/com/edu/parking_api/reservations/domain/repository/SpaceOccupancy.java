package com.edu.parking_api.reservations.domain.repository;

import com.edu.parking_api.reservations.domain.model.ReservationStatus;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Consulta de ocupación de plazas por reservas. Una plaza está ocupada en un intervalo si tiene una
 * reserva en un estado bloqueante que cumple:
 * {@code existing.start_at < requested.end_at AND existing.end_at > requested.start_at}.
 * Los intervalos contiguos (una termina justo cuando empieza la otra) no se solapan.
 */
public interface SpaceOccupancy {

    /** Ids de las plazas del estacionamiento ocupadas en [from, to). */
    Set<UUID> findOccupiedSpaceIds(UUID parkingId, Instant from, Instant to);

    /** Reservas bloqueantes activas en el instante {@code at} ({@code start_at <= at < end_at}). */
    List<ActiveReservationSummary> findActiveReservationsAt(UUID parkingId, Instant at);

    record ActiveReservationSummary(
            UUID reservationId,
            UUID spaceId,
            ReservationStatus status,
            String licensePlate,
            Instant startsAt,
            Instant endsAt
    ) {}
}
