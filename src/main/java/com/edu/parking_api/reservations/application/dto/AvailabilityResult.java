package com.edu.parking_api.reservations.application.dto;

import com.edu.parking_api.schedules.domain.model.NotOperatingReason;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Disponibilidad de un estacionamiento en un intervalo. Si no opera, {@code reason} dice por qué y
 * {@code spaces} va vacía. Si opera, {@code spaces} son las plazas habilitadas y sin reservas bloqueantes.
 */
public record AvailabilityResult(
        UUID parkingId,
        Instant from,
        Instant to,
        boolean operating,
        NotOperatingReason reason,
        String timezone,
        List<ParkingSpace> spaces
) {}
