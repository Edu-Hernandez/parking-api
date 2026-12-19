package com.edu.parking_api.auth.domain.model;

import java.util.UUID;

// Identidad autenticada a partir de un access token válido.
public record AuthenticatedUser(
        UUID id,
        String email,
        int tokenVersion
) {}
