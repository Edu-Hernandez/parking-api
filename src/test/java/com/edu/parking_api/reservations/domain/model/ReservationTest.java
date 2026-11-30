package com.edu.parking_api.reservations.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.parkings.domain.model.NightPackage;
import com.edu.parking_api.reservations.domain.exception.InvalidReservationStateException;
import com.edu.parking_api.reservations.domain.exception.PaymentExceedsBalanceException;
import com.edu.parking_api.reservations.domain.pricing.PricingTerms;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Lima es UTC-5 todo el año: 14:00Z son las 09:00. La reserva base es de 09:00 a 11:00 a 5 por hora (total 10).
 */
class ReservationTest {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final Instant START = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant END = Instant.parse("2026-06-01T16:00:00Z");

    private final UUID userId = UUID.randomUUID();
    private final UUID customerId = UUID.randomUUID();
    private final UUID spaceId = UUID.randomUUID();

    @Test
    void selfServiceBookingIsConfirmedAndOwnedByTheUser() {
        Reservation reservation = confirmed();

        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        assertTrue(reservation.isOwnedBy(userId));
        assertFalse(reservation.isOwnedBy(UUID.randomUUID()));
        assertNull(reservation.getCustomerId());
        assertEquals("ABC123", reservation.getLicensePlate());
        assertEquals(VehicleType.CAR, reservation.getVehicleType());
        assertEquals(new BigDecimal("10.00"), reservation.getTotalAmount());
        assertEquals(new BigDecimal("0.00"), reservation.getPaidAmount());
        assertEquals(PaymentStatus.UNPAID, reservation.paymentStatus());
        assertEquals(new BigDecimal("10.00"), reservation.balanceDue());
        assertEquals("PEN", reservation.getCurrency());
        assertEquals("America/Lima", reservation.getTimezoneSnapshot());
    }

    @Test
    void counterBookingIsConfirmedOrInProgressWhenTheVehicleEntersNow() {
        Reservation scheduled = Reservation.bookAtCounter(customerId, spaceId, vehicle(), quote(), false, START);
        Reservation entering = Reservation.bookAtCounter(customerId, spaceId, vehicle(), quote(), true, START);

        assertEquals(ReservationStatus.CONFIRMED, scheduled.getStatus());
        assertNull(scheduled.getCheckedInAt());
        assertEquals(customerId, scheduled.getCustomerId());
        assertNull(scheduled.getUserId());
        assertFalse(scheduled.isOwnedBy(userId));
        assertEquals(ReservationStatus.IN_PROGRESS, entering.getStatus());
        assertEquals(START, entering.getCheckedInAt());
    }

    @Test
    void thePricingTermsAreRebuiltFromTheSnapshot() {
        NightPackage night = new NightPackage(new BigDecimal("5"), LocalTime.of(20, 0), LocalTime.of(8, 0));
        Reservation reservation = Reservation.bookForUser(userId, spaceId, vehicle(),
                quote(new PricingTerms(ReservationType.HOURLY, new BigDecimal("5.00"), new BigDecimal("40.00"), night, LIMA)));

        PricingTerms terms = reservation.pricingTerms();

        assertEquals(ReservationType.HOURLY, terms.type());
        assertEquals(new BigDecimal("5.00"), terms.hourlyRate());
        assertEquals(new BigDecimal("40.00"), terms.dailyRate());
        assertEquals(night, terms.nightPackage());
        assertEquals(LIMA, terms.zone());
    }

    // ---- Confirmación y cancelación ----

    @Test
    void onlyAPendingReservationCanBeConfirmed() {
        Reservation pending = withStatus(ReservationStatus.PENDING);

        pending.confirm();

        assertEquals(ReservationStatus.CONFIRMED, pending.getStatus());
        assertThrows(InvalidReservationStateException.class, pending::confirm);
    }

    @Test
    void theOwnerCancelsOnlyBeforeTheStart() {
        Reservation reservation = confirmed();

        assertThrows(InvalidReservationStateException.class, () -> reservation.cancelByOwner(START));
        assertThrows(InvalidReservationStateException.class, () -> reservation.cancelByOwner(START.plusSeconds(60)));
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());

        reservation.cancelByOwner(START.minusSeconds(1));

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
    }

    @Test
    void anOperatorCancelsAPendingOrConfirmedReservationEvenAfterTheStart() {
        Reservation confirmed = confirmed();
        Reservation pending = withStatus(ReservationStatus.PENDING);

        confirmed.cancelByOperator();
        pending.cancelByOperator();

        assertEquals(ReservationStatus.CANCELLED, confirmed.getStatus());
        assertEquals(ReservationStatus.CANCELLED, pending.getStatus());
    }

    @Test
    void aReservationThatAlreadyEnteredOrEndedCannotBeCancelled() {
        Reservation inProgress = confirmed();
        inProgress.checkIn(START);
        Reservation cancelled = confirmed();
        cancelled.cancelByOperator();

        assertThrows(InvalidReservationStateException.class, inProgress::cancelByOperator);
        assertThrows(InvalidReservationStateException.class, () -> inProgress.cancelByOwner(START.minusSeconds(60)));
        assertThrows(InvalidReservationStateException.class, cancelled::cancelByOperator);
    }

    // ---- No presentado ----

    @Test
    void noShowIsOnlyPossibleAfterTheStartOfAConfirmedReservation() {
        Reservation reservation = confirmed();

        assertThrows(InvalidReservationStateException.class, () -> reservation.markNoShow(START.minusSeconds(1)));

        reservation.markNoShow(START);

        assertEquals(ReservationStatus.NO_SHOW, reservation.getStatus());
        assertThrows(InvalidReservationStateException.class, () -> reservation.markNoShow(START));
        assertThrows(InvalidReservationStateException.class,
                () -> withStatus(ReservationStatus.PENDING).markNoShow(START.plusSeconds(60)));
    }

    // ---- Ingreso y salida ----

    @Test
    void checkInIsOnlyPossibleInsideTheReservedWindow() {
        assertThrows(InvalidReservationStateException.class, () -> confirmed().checkIn(START.minusSeconds(1)));
        assertThrows(InvalidReservationStateException.class, () -> confirmed().checkIn(END));
        assertThrows(InvalidReservationStateException.class,
                () -> withStatus(ReservationStatus.PENDING).checkIn(START.plusSeconds(60)));

        Reservation reservation = confirmed();
        Instant arrival = START.plusSeconds(600);
        reservation.checkIn(arrival);

        assertEquals(ReservationStatus.IN_PROGRESS, reservation.getStatus());
        assertEquals(arrival, reservation.getCheckedInAt());
        assertThrows(InvalidReservationStateException.class, () -> reservation.checkIn(arrival));
    }

    @Test
    void checkOutOnTimeKeepsTheTotal() {
        Reservation reservation = confirmed();
        reservation.checkIn(START);

        reservation.checkOut(END);

        assertEquals(ReservationStatus.COMPLETED, reservation.getStatus());
        assertEquals(END, reservation.getCheckedOutAt());
        assertEquals(new BigDecimal("10.00"), reservation.getTotalAmount());
    }

    @Test
    void checkOutBeforeTheEndDoesNotLowerTheTotal() {
        Reservation reservation = confirmed();
        reservation.checkIn(START);

        reservation.checkOut(START.plusSeconds(1800));

        assertEquals(new BigDecimal("10.00"), reservation.getTotalAmount());
    }

    @Test
    void checkOutAfterTheEndRecalculatesTheTotalUpToTheRealExit() {
        Reservation reservation = confirmed();
        reservation.checkIn(START);

        // 09:00 a 12:30 son 3,5 horas: se cobran 4.
        reservation.checkOut(START.plusSeconds(3 * 3600 + 1800));

        assertEquals(new BigDecimal("20.00"), reservation.getTotalAmount());
        assertEquals(new BigDecimal("20.00"), reservation.balanceDue());
    }

    @Test
    void overstayLeavesAPaidReservationWithABalance() {
        Reservation reservation = confirmed();
        reservation.registerPayment(new BigDecimal("10"), PaymentMethod.CASH, START);
        assertEquals(PaymentStatus.PAID, reservation.paymentStatus());
        reservation.checkIn(START);

        reservation.checkOut(START.plusSeconds(4 * 3600));

        assertEquals(new BigDecimal("20.00"), reservation.getTotalAmount());
        assertEquals(PaymentStatus.PARTIAL, reservation.paymentStatus());
        assertEquals(new BigDecimal("10.00"), reservation.balanceDue());
    }

    @Test
    void checkOutRequiresAReservationInProgress() {
        assertThrows(InvalidReservationStateException.class, () -> confirmed().checkOut(END));
        Reservation completed = confirmed();
        completed.checkIn(START);
        completed.checkOut(END);
        assertThrows(InvalidReservationStateException.class, () -> completed.checkOut(END));
    }

    // ---- Pago ----

    @Test
    void paymentsAccumulateUntilThePaymentIsComplete() {
        Reservation reservation = confirmed();

        reservation.registerPayment(new BigDecimal("4"), PaymentMethod.CASH, START);

        assertEquals(PaymentStatus.PARTIAL, reservation.paymentStatus());
        assertEquals(new BigDecimal("4.00"), reservation.getPaidAmount());
        assertEquals(new BigDecimal("6.00"), reservation.balanceDue());
        assertEquals(PaymentMethod.CASH, reservation.getPaymentMethod());

        Instant later = START.plusSeconds(60);
        reservation.registerPayment(new BigDecimal("6.00"), PaymentMethod.CARD, later);

        assertEquals(PaymentStatus.PAID, reservation.paymentStatus());
        assertEquals(new BigDecimal("10.00"), reservation.getPaidAmount());
        assertEquals(new BigDecimal("0.00"), reservation.balanceDue());
        assertEquals(PaymentMethod.CARD, reservation.getPaymentMethod());
        assertEquals(later, reservation.getPaidAt());
    }

    @Test
    void aPaymentCannotExceedTheBalance() {
        Reservation reservation = confirmed();
        reservation.registerPayment(new BigDecimal("4"), PaymentMethod.CASH, START);

        assertThrows(PaymentExceedsBalanceException.class,
                () -> reservation.registerPayment(new BigDecimal("6.01"), PaymentMethod.CASH, START));
        assertEquals(new BigDecimal("4.00"), reservation.getPaidAmount());
    }

    @Test
    void invalidPaymentsAreRejected() {
        Reservation reservation = confirmed();

        assertThrows(InvalidInputException.class, () -> reservation.registerPayment(BigDecimal.ZERO, PaymentMethod.CASH, START));
        assertThrows(InvalidInputException.class, () -> reservation.registerPayment(new BigDecimal("-1"), PaymentMethod.CASH, START));
        assertThrows(InvalidInputException.class, () -> reservation.registerPayment(null, PaymentMethod.CASH, START));
        assertThrows(InvalidInputException.class, () -> reservation.registerPayment(new BigDecimal("1.005"), PaymentMethod.CASH, START));
        assertThrows(InvalidInputException.class, () -> reservation.registerPayment(new BigDecimal("1"), null, START));
        assertEquals(PaymentStatus.UNPAID, reservation.paymentStatus());
    }

    @Test
    void noPaymentsOnCancelledOrNoShowReservations() {
        Reservation cancelled = confirmed();
        cancelled.cancelByOperator();
        Reservation noShow = confirmed();
        noShow.markNoShow(START);

        assertThrows(InvalidReservationStateException.class,
                () -> cancelled.registerPayment(BigDecimal.ONE, PaymentMethod.CASH, START));
        assertThrows(InvalidReservationStateException.class,
                () -> noShow.registerPayment(BigDecimal.ONE, PaymentMethod.CASH, START));
    }

    @Test
    void aCompletedReservationCanStillBePaidAtTheExit() {
        Reservation reservation = confirmed();
        reservation.checkIn(START);
        reservation.checkOut(END);

        reservation.registerPayment(new BigDecimal("10"), PaymentMethod.CASH, END);

        assertEquals(PaymentStatus.PAID, reservation.paymentStatus());
    }

    // ---- Auxiliares ----

    private Reservation confirmed() {
        return Reservation.bookForUser(userId, spaceId, vehicle(), quote());
    }

    private Reservation withStatus(ReservationStatus status) {
        Reservation base = confirmed();
        return Reservation.reconstitute(new Reservation.State(
                UUID.randomUUID(), base.getParkingSpaceId(), base.getUserId(), base.getCustomerId(), base.getVehicleId(),
                base.getLicensePlate(), base.getVehicleType(), base.getType(), base.getStartAt(), base.getEndAt(),
                base.getHourlyRateSnapshot(), base.getDailyRateSnapshot(), base.getNightPackageSnapshot(),
                base.getCurrency(), base.getTimezoneSnapshot(), base.getTotalAmount(), status, null, null,
                base.getPaidAmount(), null, null, Instant.now(), Instant.now(), 0L));
    }

    private Vehicle vehicle() {
        return Vehicle.reconstitute(UUID.randomUUID(), userId, null, null, "ABC123", VehicleType.CAR,
                null, null, null, Instant.now());
    }

    private static ReservationQuote quote() {
        return quote(new PricingTerms(ReservationType.HOURLY, new BigDecimal("5.00"), null, null, LIMA));
    }

    private static ReservationQuote quote(PricingTerms terms) {
        return new ReservationQuote(terms.type(), START, END, terms, "PEN", new BigDecimal("10.00"));
    }
}
