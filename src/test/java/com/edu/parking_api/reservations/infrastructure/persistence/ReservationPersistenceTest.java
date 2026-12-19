package com.edu.parking_api.reservations.infrastructure.persistence;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.parkings.domain.model.NightPackage;
import com.edu.parking_api.reservations.domain.exception.SpaceNotAvailableException;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.model.PaymentStatus;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.reservations.domain.pricing.PricingTerms;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.ReservationFilter;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import com.edu.parking_api.support.DbSeeder;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mapeo, restricciones y consultas de reservas contra PostgreSQL. Todo se revierte al terminar cada prueba.
 * 2026-06-01 es lunes; Lima es UTC-5: 14:00Z son las 09:00.
 */
@SpringBootTest
@Transactional
class ReservationPersistenceTest {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final Instant NINE = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant ELEVEN = Instant.parse("2026-06-01T16:00:00Z");

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private EntityManager entityManager;

    private DbSeeder seeder;
    private UUID companyId;
    private UUID parkingId;
    private UUID spaceId;
    private UUID userId;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        seeder = new DbSeeder(entityManager);
        companyId = seeder.company();
        parkingId = seeder.parking(companyId);
        spaceId = seeder.space(parkingId, "A1", "CAR");
        userId = seeder.user();
        vehicle = vehicleRepository.save(Vehicle.register(userId, plate(), VehicleType.CAR, null, null, null));
    }

    @Test
    void savesAndReadsBackEveryField() {
        NightPackage night = new NightPackage(new BigDecimal("5"), LocalTime.of(20, 0), LocalTime.of(8, 0));
        PricingTerms terms = new PricingTerms(
                ReservationType.HOURLY, new BigDecimal("5.00"), new BigDecimal("40.00"), night, LIMA);

        Reservation saved = reservationRepository.save(
                Reservation.bookForUser(userId, spaceId, vehicle, quote(terms, NINE, ELEVEN)));

        Reservation found = reservationRepository.findByIdAndUserId(saved.getId(), userId).orElseThrow();
        assertEquals(spaceId, found.getParkingSpaceId());
        assertEquals(userId, found.getUserId());
        assertNull(found.getCustomerId());
        assertEquals(vehicle.getId(), found.getVehicleId());
        assertEquals(vehicle.getLicensePlate(), found.getLicensePlate());
        assertEquals(VehicleType.CAR, found.getVehicleType());
        assertEquals(ReservationType.HOURLY, found.getType());
        assertEquals(ReservationStatus.CONFIRMED, found.getStatus());
        assertEquals(new BigDecimal("5.00"), found.getHourlyRateSnapshot());
        assertEquals(new BigDecimal("40.00"), found.getDailyRateSnapshot());
        assertEquals(night, found.getNightPackageSnapshot());
        assertEquals("PEN", found.getCurrency());
        assertEquals("America/Lima", found.getTimezoneSnapshot());
        assertEquals(new BigDecimal("10.00"), found.getTotalAmount());
        assertEquals(new BigDecimal("0.00"), found.getPaidAmount());
        assertEquals(PaymentStatus.UNPAID, found.paymentStatus());
        assertNotNull(found.getCreatedAt());
        assertEquals(0L, found.getVersion());
        assertEquals(terms.zone(), found.pricingTerms().zone());
    }

    @Test
    void aCounterReservationStoresTheCustomerAndNoUser() {
        UUID customerId = UUID.randomUUID();
        seeder.execute("INSERT INTO customers (id, company_id, document_number, first_name, last_name, phone) "
                + "VALUES (?1, ?2, '45123678', 'Ana', 'Pérez', '999888777')", customerId, companyId);
        Vehicle customerVehicle = vehicleRepository.save(Vehicle.registerForCustomer(
                customerId, companyId, plate(), VehicleType.CAR, null, null, null));

        Reservation saved = reservationRepository.save(Reservation.bookAtCounter(
                customerId, spaceId, customerVehicle, quote(NINE, ELEVEN), true, NINE));

        Reservation found = reservationRepository.findByIdAndCompanyId(saved.getId(), companyId).orElseThrow();
        assertEquals(customerId, found.getCustomerId());
        assertNull(found.getUserId());
        assertEquals(ReservationStatus.IN_PROGRESS, found.getStatus());
        assertEquals(NINE, found.getCheckedInAt());
    }

    @Test
    void transitionsAndPaymentsArePersistedAndAdvanceTheVersion() {
        Reservation saved = reservationRepository.save(book(NINE, ELEVEN));
        assertEquals(0L, saved.getVersion());

        saved.registerPayment(new BigDecimal("4"), PaymentMethod.CASH, NINE);
        saved.checkIn(NINE);
        Reservation updated = reservationRepository.save(saved);

        assertEquals(1L, updated.getVersion());
        Reservation found = reservationRepository.findByIdAndUserId(saved.getId(), userId).orElseThrow();
        assertEquals(ReservationStatus.IN_PROGRESS, found.getStatus());
        assertEquals(NINE, found.getCheckedInAt());
        assertEquals(new BigDecimal("4.00"), found.getPaidAmount());
        assertEquals(PaymentMethod.CASH, found.getPaymentMethod());
        assertEquals(PaymentStatus.PARTIAL, found.paymentStatus());
    }

    // ---- Solapes ----

    @Test
    void anOverlappingBlockingReservationOnTheSameSpaceIsRejected() {
        reservationRepository.save(book(NINE, ELEVEN));

        assertThrows(SpaceNotAvailableException.class,
                () -> reservationRepository.save(book(NINE.plusSeconds(3600), ELEVEN.plusSeconds(3600))));
    }

    @Test
    void contiguousReservationsAndOtherSpacesDoNotOverlap() {
        reservationRepository.save(book(NINE, ELEVEN));

        assertDoesNotThrow(() -> reservationRepository.save(book(ELEVEN, ELEVEN.plusSeconds(3600))));
        assertDoesNotThrow(() -> reservationRepository.save(book(NINE.minusSeconds(3600), NINE)));
        UUID otherSpace = seeder.space(parkingId, "A2", "CAR");
        assertDoesNotThrow(() -> reservationRepository.save(book(otherSpace, NINE, ELEVEN)));
    }

    @Test
    void aCancelledReservationReleasesTheSpaceAndAnInProgressOneBlocksIt() {
        Reservation first = reservationRepository.save(book(NINE, ELEVEN));
        first.cancelByOperator();
        reservationRepository.save(first);

        Reservation second = reservationRepository.save(book(NINE, ELEVEN));
        second.checkIn(NINE);
        reservationRepository.save(second);

        assertThrows(SpaceNotAvailableException.class, () -> reservationRepository.save(book(NINE, ELEVEN)));
    }

    // ---- Bloqueo optimista ----

    @Test
    void aStaleCopyCannotOverwriteANewerVersion() {
        UUID id = reservationRepository.save(book(NINE, ELEVEN)).getId();
        entityManager.flush();
        entityManager.clear();
        Reservation first = reservationRepository.findByIdAndUserId(id, userId).orElseThrow();
        Reservation stale = reservationRepository.findByIdAndUserId(id, userId).orElseThrow();

        first.cancelByOperator();
        reservationRepository.save(first);

        stale.checkIn(NINE);
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> reservationRepository.save(stale));
    }

    // ---- Consultas ----

    @Test
    void aReservationIsOnlyFoundByItsOwnerAndByTheCompanyOfItsParking() {
        UUID id = reservationRepository.save(book(NINE, ELEVEN)).getId();

        assertTrue(reservationRepository.findByIdAndUserId(id, userId).isPresent());
        assertTrue(reservationRepository.findByIdAndUserId(id, seeder.user()).isEmpty());
        assertTrue(reservationRepository.findByIdAndCompanyId(id, companyId).isPresent());
        assertTrue(reservationRepository.findByIdAndCompanyId(id, seeder.company()).isEmpty());
    }

    @Test
    void listsTheUsersReservationsLatestFirstWithFilters() {
        Reservation early = reservationRepository.save(book(NINE, ELEVEN));
        Reservation late = reservationRepository.save(book(NINE.plusSeconds(86_400), ELEVEN.plusSeconds(86_400)));
        Reservation cancelled = reservationRepository.save(book(NINE.plusSeconds(172_800), ELEVEN.plusSeconds(172_800)));
        cancelled.cancelByOperator();
        reservationRepository.save(cancelled);

        UUID otherUser = seeder.user();
        Vehicle otherVehicle = vehicleRepository.save(Vehicle.register(otherUser, plate(), VehicleType.CAR, null, null, null));
        reservationRepository.save(Reservation.bookForUser(otherUser, spaceId, otherVehicle,
                quote(NINE.plusSeconds(259_200), ELEVEN.plusSeconds(259_200))));

        PageResult<Reservation> all = reservationRepository.findByUserId(userId, ReservationFilter.none(), 0, 10);
        assertEquals(3, all.totalItems());
        assertEquals(List.of(cancelled.getId(), late.getId(), early.getId()), ids(all));

        assertEquals(List.of(late.getId(), early.getId()), ids(reservationRepository.findByUserId(
                userId, new ReservationFilter(ReservationStatus.CONFIRMED, null, null, null), 0, 10)));
        assertEquals(List.of(late.getId()), ids(reservationRepository.findByUserId(
                userId, new ReservationFilter(null, null, NINE.plusSeconds(86_400), ELEVEN.plusSeconds(86_400)), 0, 10)));
        // Solape, no inclusión: ELEVEN es el fin de la primera reserva y no la toca.
        assertEquals(List.of(), ids(reservationRepository.findByUserId(
                userId, new ReservationFilter(null, null, ELEVEN, NINE.plusSeconds(3600 * 20)), 0, 10)));
        assertEquals(2, reservationRepository.findByUserId(userId, ReservationFilter.none(), 0, 2).items().size());
        assertEquals(1, reservationRepository.findByUserId(userId, ReservationFilter.none(), 1, 2).items().size());
    }

    @Test
    void listsTheCompanyReservationsByParkingAndNeverFromAnotherCompany() {
        Reservation mine = reservationRepository.save(book(NINE, ELEVEN));
        UUID otherParking = seeder.parking(companyId);
        UUID spaceInOtherParking = seeder.space(otherParking, "B1", "CAR");
        Reservation inOtherParking = reservationRepository.save(book(spaceInOtherParking, NINE, ELEVEN));

        UUID foreignCompany = seeder.company();
        UUID foreignParking = seeder.parking(foreignCompany);
        UUID foreignSpace = seeder.space(foreignParking, "C1", "CAR");
        Reservation foreign = reservationRepository.save(book(foreignSpace, NINE, ELEVEN));

        List<UUID> companyReservations = ids(reservationRepository.findByCompanyId(companyId, ReservationFilter.none(), 0, 10));
        assertTrue(companyReservations.containsAll(List.of(mine.getId(), inOtherParking.getId())));
        assertFalse(companyReservations.contains(foreign.getId()));

        assertEquals(List.of(inOtherParking.getId()), ids(reservationRepository.findByCompanyId(
                companyId, new ReservationFilter(null, otherParking, null, null), 0, 10)));
        // Filtrar por un estacionamiento de otra empresa no filtra nada de esa empresa.
        assertEquals(List.of(), ids(reservationRepository.findByCompanyId(
                companyId, new ReservationFilter(null, foreignParking, null, null), 0, 10)));
    }

    // ---- Auxiliares ----

    private Reservation book(Instant start, Instant end) {
        return book(spaceId, start, end);
    }

    private Reservation book(UUID space, Instant start, Instant end) {
        return Reservation.bookForUser(userId, space, vehicle, quote(start, end));
    }

    private static ReservationQuote quote(Instant start, Instant end) {
        return quote(new PricingTerms(ReservationType.HOURLY, new BigDecimal("5.00"), null, null, LIMA), start, end);
    }

    private static ReservationQuote quote(PricingTerms terms, Instant start, Instant end) {
        return new ReservationQuote(terms.type(), start, end, terms, "PEN", new BigDecimal("10.00"));
    }

    private static List<UUID> ids(PageResult<Reservation> page) {
        return page.items().stream().map(reservation -> reservation.getId()).toList();
    }

    private static String plate() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 7).toUpperCase();
    }
}
