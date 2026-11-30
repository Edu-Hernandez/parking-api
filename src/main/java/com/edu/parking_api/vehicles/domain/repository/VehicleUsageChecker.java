package com.edu.parking_api.vehicles.domain.repository;

import java.util.UUID;

/**
 * Responde si un vehículo debe conservarse porque alguna reserva lo referencia.
 */
public interface VehicleUsageChecker {

    boolean isReferencedByReservations(UUID vehicleId);
}
