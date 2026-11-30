package com.edu.parking_api.reservations.infrastructure.persistence;

import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prueba la consulta SQL de ocupación contra PostgreSQL. Todo se inserta dentro de la transacción
 * de la prueba y se revierte al terminar: no queda ningún dato en la base.
 */
@SpringBootTest
@Transactional
class SpaceOccupancyAdapterTest {

    private static final Instant NINE = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant ELEVEN = Instant.parse("2026-06-01T16:00:00Z");

    @Autowired
    private SpaceOccupancy spaceOccupancy;

    @Autowired
    private EntityManager entityManager;

    private UUID userId;
    private UUID parkingId;
    private UUID spaceId;
    private UUID otherSpaceId;

    @BeforeEach
    void insertBaseData() {
        String unique = UUID.randomUUID().toString().replace("-", "");
        userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        parkingId = UUID.randomUUID();
        spaceId = UUID.randomUUID();
        otherSpaceId = UUID.randomUUID();

        execute("INSERT INTO users (id, document_number, first_name, last_name, email, password_hash) "
                + "VALUES (?1, ?2, 'Test', 'User', ?3, 'hash')", userId, unique.substring(0, 12), unique + "@test.local");
        execute("INSERT INTO companies (id, business_name) VALUES (?1, 'Test SA')", companyId);
        execute("INSERT INTO parkings (id, company_id, name, address) VALUES (?1, ?2, 'Sede', 'Dir')", parkingId, companyId);
        insertSpace(spaceId, "A1");
        insertSpace(otherSpaceId, "A2");
    }

    @Test
    void reservedSpaceInTheSameIntervalIsOccupied() {
        insertReservation(spaceId, ReservationStatus.CONFIRMED, NINE, ELEVEN);

        assertEquals(Set.of(spaceId), spaceOccupancy.findOccupiedSpaceIds(parkingId, NINE, ELEVEN));
    }

    @Test
    void partialOverlapOnEitherSideIsOccupied() {
        insertReservation(spaceId, ReservationStatus.CONFIRMED, NINE, ELEVEN);

        assertEquals(Set.of(spaceId), spaceOccupancy.findOccupiedSpaceIds(
                parkingId, NINE.minusSeconds(3600), NINE.plusSeconds(60)));
        assertEquals(Set.of(spaceId), spaceOccupancy.findOccupiedSpaceIds(
                parkingId, ELEVEN.minusSeconds(60), ELEVEN.plusSeconds(3600)));
    }

    @Test
    void requestedIntervalInsideOrAroundAReservationIsOccupied() {
        insertReservation(spaceId, ReservationStatus.CONFIRMED, NINE, ELEVEN);

        assertEquals(Set.of(spaceId), spaceOccupancy.findOccupiedSpaceIds(
                parkingId, NINE.plusSeconds(600), ELEVEN.minusSeconds(600)));
        assertEquals(Set.of(spaceId), spaceOccupancy.findOccupiedSpaceIds(
                parkingId, NINE.minusSeconds(3600), ELEVEN.plusSeconds(3600)));
    }

    @Test
    void contiguousIntervalsDoNotOverlapOnEitherSide() {
        insertReservation(spaceId, ReservationStatus.CONFIRMED, NINE, ELEVEN);

        // Termina justo cuando empieza la reserva existente.
        assertEquals(Set.of(), spaceOccupancy.findOccupiedSpaceIds(parkingId, NINE.minusSeconds(7200), NINE));
        // Empieza justo cuando termina la reserva existente.
        assertEquals(Set.of(), spaceOccupancy.findOccupiedSpaceIds(parkingId, ELEVEN, ELEVEN.plusSeconds(7200)));
    }

    @Test
    void reservationCrossingMidnightBlocksBothSidesOfMidnight() {
        // 23:00 a 01:00 hora de Lima: 2026-06-02T04:00Z a 06:00Z.
        Instant start = Instant.parse("2026-06-02T04:00:00Z");
        Instant end = Instant.parse("2026-06-02T06:00:00Z");
        insertReservation(spaceId, ReservationStatus.CONFIRMED, start, end);
        Instant midnight = Instant.parse("2026-06-02T05:00:00Z");

        assertEquals(Set.of(spaceId),
                spaceOccupancy.findOccupiedSpaceIds(parkingId, midnight.minusSeconds(1800), midnight));
        assertEquals(Set.of(spaceId),
                spaceOccupancy.findOccupiedSpaceIds(parkingId, midnight, midnight.plusSeconds(1800)));
        assertEquals(Set.of(),
                spaceOccupancy.findOccupiedSpaceIds(parkingId, end, end.plusSeconds(3600)));
    }

    @Test
    void pendingAndConfirmedBlockCapacity() {
        insertReservation(spaceId, ReservationStatus.PENDING, NINE, ELEVEN);
        insertReservation(otherSpaceId, ReservationStatus.CONFIRMED, NINE, ELEVEN);

        assertEquals(Set.of(spaceId, otherSpaceId), spaceOccupancy.findOccupiedSpaceIds(parkingId, NINE, ELEVEN));
    }

    @Test
    void inProgressBlocksCapacity() {
        insertReservation(spaceId, ReservationStatus.IN_PROGRESS, NINE, ELEVEN);

        assertEquals(Set.of(spaceId), spaceOccupancy.findOccupiedSpaceIds(parkingId, NINE, ELEVEN));
    }

    @Test
    void terminalStatesReleaseTheSpace() {
        insertReservation(spaceId, ReservationStatus.CANCELLED, NINE, ELEVEN);
        insertReservation(otherSpaceId, ReservationStatus.NO_SHOW, NINE, ELEVEN);

        assertEquals(Set.of(), spaceOccupancy.findOccupiedSpaceIds(parkingId, NINE, ELEVEN));
    }

    @Test
    void completedReservationDoesNotBlockTheSpace() {
        insertReservation(spaceId, ReservationStatus.COMPLETED, NINE, ELEVEN);

        assertEquals(Set.of(), spaceOccupancy.findOccupiedSpaceIds(parkingId, NINE, ELEVEN));
    }

    @Test
    void reservationsOfOtherParkingsDoNotCount() {
        UUID companyId = UUID.randomUUID();
        UUID anotherParkingId = UUID.randomUUID();
        UUID anotherSpaceId = UUID.randomUUID();
        execute("INSERT INTO companies (id, business_name) VALUES (?1, 'Otra SA')", companyId);
        execute("INSERT INTO parkings (id, company_id, name, address) VALUES (?1, ?2, 'Otra', 'Dir')",
                anotherParkingId, companyId);
        execute("INSERT INTO parking_spaces (id, parking_id, code, space_type, hourly_rate) "
                + "VALUES (?1, ?2, 'B1', 'CAR', 5)", anotherSpaceId, anotherParkingId);
        insertReservation(anotherSpaceId, ReservationStatus.CONFIRMED, NINE, ELEVEN);

        assertEquals(Set.of(), spaceOccupancy.findOccupiedSpaceIds(parkingId, NINE, ELEVEN));
    }

    private void insertSpace(UUID id, String code) {
        execute("INSERT INTO parking_spaces (id, parking_id, code, space_type, hourly_rate) "
                + "VALUES (?1, ?2, ?3, 'CAR', 5)", id, parkingId, code);
    }

    private void insertReservation(UUID space, ReservationStatus status, Instant start, Instant end) {
        // La base exige ingreso para IN_PROGRESS y COMPLETED, y salida para COMPLETED.
        boolean checkedIn = status == ReservationStatus.IN_PROGRESS || status == ReservationStatus.COMPLETED;
        boolean checkedOut = status == ReservationStatus.COMPLETED;
        execute("INSERT INTO reservations (parking_space_id, user_id, license_plate, vehicle_type, reservation_type, "
                        + "start_at, end_at, hourly_rate_snapshot, total_amount, status, checked_in_at, checked_out_at) "
                        + "VALUES (?1, ?2, 'ABC123', 'CAR', 'HOURLY', ?3, ?4, 5, 10, ?5, ?6, ?7)",
                space, userId, start, end, status.name(), checkedIn ? start : null, checkedOut ? end : null);
    }

    private void execute(String sql, Object... parameters) {
        var query = entityManager.createNativeQuery(sql);
        for (int i = 0; i < parameters.length; i++) {
            query.setParameter(i + 1, parameters[i]);
        }
        query.executeUpdate();
    }
}
