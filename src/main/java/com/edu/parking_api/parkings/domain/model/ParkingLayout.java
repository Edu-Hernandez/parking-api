package com.edu.parking_api.parkings.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Plano gráfico de un estacionamiento. Guarda la geometría serializada en JSON (esquema v1);
 * el estado operativo de cada plaza se calcula aparte cruzando {@code parking_spaces} y reservas.
 */
public record ParkingLayout(
        UUID parkingId,
        int schemaVersion,
        String layoutJson,
        Instant updatedAt
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;
}
