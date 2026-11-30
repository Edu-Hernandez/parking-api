package com.edu.parking_api.reservations.presentation.dto;

import com.edu.parking_api.schedules.domain.model.NotOperatingReason;
import com.edu.parking_api.spaces.domain.model.SpaceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * {@code reason} es null si el estacionamiento opera en el intervalo. {@code spaces} son las plazas
 * que se pueden reservar: sin estado administrativo ni datos internos.
 */
public record AvailabilityResponse(
        UUID parkingId,
        Instant from,
        Instant to,
        boolean operating,
        NotOperatingReason reason,
        String timezone,
        List<AvailableSpaceResponse> spaces
) {

    public record AvailableSpaceResponse(
            UUID id,
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate
    ) {}
}
