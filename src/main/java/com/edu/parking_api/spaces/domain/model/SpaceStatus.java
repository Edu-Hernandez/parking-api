package com.edu.parking_api.spaces.domain.model;

/**
 * Estado administrativo de la plaza: lo decide quien administra el estacionamiento.
 * No es disponibilidad: que una plaza esté AVAILABLE solo significa que está habilitada
 * para recibir reservas. Si está libre en un rango de fechas se calcula con las reservas.
 */
public enum SpaceStatus {
    AVAILABLE,
    MAINTENANCE,
    INACTIVE
}
