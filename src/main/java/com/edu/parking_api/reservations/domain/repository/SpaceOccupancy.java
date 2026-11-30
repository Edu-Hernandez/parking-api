package com.edu.parking_api.reservations.domain.repository;

import java.time.Instant;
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
}
