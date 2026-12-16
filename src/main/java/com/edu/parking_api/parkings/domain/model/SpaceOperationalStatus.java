package com.edu.parking_api.parkings.domain.model;

/**
 * Estado operativo en vivo de una plaza, calculado a partir de su estado administrativo
 * ({@code SpaceStatus}) y las reservas bloqueantes en un instante dado.
 */
public enum SpaceOperationalStatus {
    FREE,
    OCCUPIED,
    RESERVED,
    MAINTENANCE,
    INACTIVE
}
