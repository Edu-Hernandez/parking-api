package com.edu.parking_api.spaces.presentation.dto;

import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * status es el estado administrativo. No indica si la plaza está libre u ocupada:
 * eso depende de las reservas y no forma parte de esta respuesta.
 */
public record ParkingSpaceResponse(
        UUID id,
        UUID parkingId,
        String code,
        String description,
        SpaceType spaceType,
        BigDecimal hourlyRate,
        BigDecimal dailyRate,
        SpaceStatus status,
        Instant createdAt,
        Instant updatedAt
) {}
