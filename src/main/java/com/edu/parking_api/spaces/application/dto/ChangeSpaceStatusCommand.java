package com.edu.parking_api.spaces.application.dto;

import com.edu.parking_api.spaces.domain.model.SpaceStatus;

import java.util.UUID;

public record ChangeSpaceStatusCommand(
        UUID companyId,
        UUID parkingId,
        UUID spaceId,
        SpaceStatus status
) {}
