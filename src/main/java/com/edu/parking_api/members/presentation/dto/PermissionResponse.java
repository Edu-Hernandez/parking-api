package com.edu.parking_api.members.presentation.dto;

import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String code,
        String description
) {}
