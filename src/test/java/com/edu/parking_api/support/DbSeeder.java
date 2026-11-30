package com.edu.parking_api.support;

import jakarta.persistence.EntityManager;

import java.util.UUID;

/**
 * Inserta filas mínimas con SQL nativo para las pruebas contra PostgreSQL. Cada llamada devuelve el
 * id creado. Funciona dentro de una transacción de prueba (que se revierte sola) o con
 * transacciones propias, en cuyo caso quien lo usa debe borrar lo que crea.
 */
public final class DbSeeder {

    private final EntityManager entityManager;

    public DbSeeder(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public UUID user() {
        UUID id = UUID.randomUUID();
        String unique = id.toString().replace("-", "");
        execute("INSERT INTO users (id, document_number, first_name, last_name, email, password_hash) "
                + "VALUES (?1, ?2, 'Test', 'User', ?3, 'hash')", id, unique.substring(0, 12), unique + "@test.local");
        return id;
    }

    public UUID company() {
        UUID id = UUID.randomUUID();
        execute("INSERT INTO companies (id, business_name) VALUES (?1, 'Test SA')", id);
        return id;
    }

    public UUID parking(UUID companyId) {
        UUID id = UUID.randomUUID();
        execute("INSERT INTO parkings (id, company_id, name, address) VALUES (?1, ?2, 'Sede', 'Dir')", id, companyId);
        return id;
    }

    public UUID space(UUID parkingId, String code, String spaceType) {
        UUID id = UUID.randomUUID();
        execute("INSERT INTO parking_spaces (id, parking_id, code, space_type, hourly_rate, daily_rate) "
                + "VALUES (?1, ?2, ?3, ?4, 5, 40)", id, parkingId, code, spaceType);
        return id;
    }

    public void execute(String sql, Object... parameters) {
        var query = entityManager.createNativeQuery(sql);
        for (int i = 0; i < parameters.length; i++) {
            query.setParameter(i + 1, parameters[i]);
        }
        query.executeUpdate();
    }
}
