package com.edu.parking_api.spaces.application.dto;

import com.edu.parking_api.spaces.domain.model.SpaceType;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateSpaceCommand(
        UUID companyId,
        UUID parkingId,
        UUID spaceId,
        String code,
        String description,
        SpaceType spaceType,
        BigDecimal hourlyRate,
        BigDecimal dailyRate
) {}
