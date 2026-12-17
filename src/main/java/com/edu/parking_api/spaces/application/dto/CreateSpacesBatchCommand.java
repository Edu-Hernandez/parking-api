package com.edu.parking_api.spaces.application.dto;

import com.edu.parking_api.spaces.domain.model.SpaceType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateSpacesBatchCommand(
        UUID companyId,
        UUID parkingId,
        List<SpaceItem> spaces
) {
    public record SpaceItem(
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate
    ) {}
}
