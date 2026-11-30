package com.edu.parking_api.reservations;

import com.edu.parking_api.reservations.application.CreateReservationUseCase;
import com.edu.parking_api.reservations.application.dto.CreateReservationCommand;
import com.edu.parking_api.reservations.domain.exception.SpaceNotAvailableException;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.support.DbSeeder;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Varios usuarios reservan la misma plaza en el mismo intervalo exactamente a la vez, contra PostgreSQL y
 * con el caso de uso real. Solo una reserva puede quedar guardada: las demás reciben el conflicto, ya sea
 * por la comprobación previa o, cuando coinciden, por la restricción de exclusión de la base.
 *
 * <p>Las transacciones de los hilos son independientes y se confirman, así que esta prueba no puede
 * revertirse sola: crea sus propios datos y los borra al terminar.
 */
@SpringBootTest
class ReservationConcurrencyTest {

    private static final int COMPETITORS = 8;
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    @Autowired
    private CreateReservationUseCase createReservation;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transaction;
    private DbSeeder seeder;

    private UUID companyId;
    private UUID parkingId;
    private UUID spaceId;
    private final List<UUID> userIds = new ArrayList<>();
    private final List<UUID> vehicleIds = new ArrayList<>();

    @BeforeEach
    void seed() {
        transaction = new TransactionTemplate(transactionManager);
        seeder = new DbSeeder(entityManager);
        transaction.executeWithoutResult(status -> {
            companyId = seeder.company();
            parkingId = seeder.parking(companyId);
            spaceId = seeder.space(parkingId, "A1", "CAR");
            for (int day = 1; day <= 7; day++) {
                seeder.execute("INSERT INTO parking_schedules (parking_id, day_of_week, opening_time, closing_time) "
                        + "VALUES (?1, ?2, '06:00', '22:00')", parkingId, (short) day);
            }
            for (int i = 0; i < COMPETITORS; i++) {
                UUID userId = seeder.user();
                UUID vehicleId = UUID.randomUUID();
                String plate = "C" + UUID.randomUUID().toString().replace("-", "").substring(0, 7).toUpperCase();
                seeder.execute("INSERT INTO vehicles (id, user_id, license_plate, vehicle_type) VALUES (?1, ?2, ?3, 'CAR')",
                        vehicleId, userId, plate);
                userIds.add(userId);
                vehicleIds.add(vehicleId);
            }
        });
    }

    @AfterEach
    void cleanUp() {
        transaction.executeWithoutResult(status -> {
            seeder.execute("DELETE FROM reservations WHERE parking_space_id = ?1", spaceId);
            for (UUID vehicleId : vehicleIds) {
                seeder.execute("DELETE FROM vehicles WHERE id = ?1", vehicleId);
            }
            seeder.execute("DELETE FROM parking_schedules WHERE parking_id = ?1", parkingId);
            seeder.execute("DELETE FROM parking_spaces WHERE id = ?1", spaceId);
            seeder.execute("DELETE FROM parkings WHERE id = ?1", parkingId);
            seeder.execute("DELETE FROM companies WHERE id = ?1", companyId);
            for (UUID userId : userIds) {
                seeder.execute("DELETE FROM users WHERE id = ?1", userId);
            }
        });
    }

    @Test
    void onlyOneOfManySimultaneousReservationsOfTheSameSlotSurvives() throws Exception {
        // Pasado mañana de 10:00 a 12:00 en Lima: dentro del horario sembrado (06:00 a 22:00 todos los días).
        LocalDate day = LocalDate.now(LIMA).plusDays(2);
        Instant start = day.atTime(LocalTime.of(10, 0)).atZone(LIMA).toInstant();
        Instant end = day.atTime(LocalTime.of(12, 0)).atZone(LIMA).toInstant();

        ExecutorService pool = Executors.newFixedThreadPool(COMPETITORS);
        CountDownLatch ready = new CountDownLatch(COMPETITORS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Object>> attempts = new ArrayList<>();
        try {
            for (int i = 0; i < COMPETITORS; i++) {
                UUID userId = userIds.get(i);
                UUID vehicleId = vehicleIds.get(i);
                Callable<Object> attempt = () -> {
                    ready.countDown();
                    go.await();
                    try {
                        return createReservation.execute(userId, new CreateReservationCommand(
                                parkingId, spaceId, vehicleId, ReservationType.HOURLY, start, end));
                    } catch (SpaceNotAvailableException conflict) {
                        return conflict;
                    }
                };
                attempts.add(pool.submit(attempt));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "Los hilos no arrancaron a tiempo");
            go.countDown();

            int created = 0;
            int conflicts = 0;
            for (Future<Object> attempt : attempts) {
                Object outcome = attempt.get(30, TimeUnit.SECONDS);
                if (outcome instanceof SpaceNotAvailableException) {
                    conflicts++;
                } else {
                    created++;
                }
            }

            assertEquals(1, created, "Exactamente una reserva debe haberse creado");
            assertEquals(COMPETITORS - 1, conflicts);
        } finally {
            pool.shutdownNow();
        }

        Number stored = (Number) transaction.execute(status -> entityManager
                .createNativeQuery("SELECT COUNT(*) FROM reservations WHERE parking_space_id = ?1 AND status = 'CONFIRMED'")
                .setParameter(1, spaceId)
                .getSingleResult());
        assertEquals(1, stored.intValue(), "La base debe contener una sola reserva para la plaza");
    }
}
