package com.edu.parking_api.parkings.presentation.dto;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record ParkingLayoutResponse(
        UUID parkingId,
        int schemaVersion,
        JsonNode layout,
        Instant updatedAt
) {}
