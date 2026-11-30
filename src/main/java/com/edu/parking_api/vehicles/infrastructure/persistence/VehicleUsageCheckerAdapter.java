package com.edu.parking_api.vehicles.infrastructure.persistence;

import com.edu.parking_api.vehicles.domain.repository.VehicleUsageChecker;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Consulta directa a la tabla reservations, sin depender del módulo de reservas:
 * vehicles solo necesita saber si alguna fila referencia al vehículo.
 */
@Repository
public class VehicleUsageCheckerAdapter implements VehicleUsageChecker {

    private final EntityManager entityManager;

    public VehicleUsageCheckerAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public boolean isReferencedByReservations(UUID vehicleId) {
        Object result = entityManager
                .createNativeQuery("SELECT EXISTS (SELECT 1 FROM reservations WHERE vehicle_id = :vehicleId)")
                .setParameter("vehicleId", vehicleId)
                .getSingleResult();
        return Boolean.TRUE.equals(result);
    }
}
