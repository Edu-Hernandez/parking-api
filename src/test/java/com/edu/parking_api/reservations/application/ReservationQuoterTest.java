package com.edu.parking_api.reservations.application;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.parkings.domain.exception.ParkingNotActiveException;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingPricing;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.reservations.domain.exception.ParkingNotOperatingException;
import com.edu.parking_api.reservations.domain.exception.SpaceNotAvailableException;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import com.edu.parking_api.schedules.application.CheckOperatingUseCase;
import com.edu.parking_api.schedules.application.dto.OperatingCheck;
import com.edu.parking_api.schedules.domain.model.NotOperatingReason;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Lima es UTC-5 todo el año: 14:00Z son las 09:00. Ahora son las 08:00 en Lima.
 */
class ReservationQuoterTest {

    private static final Instant NOW = Instant.parse("2026-06-01T13:00:00Z");
    private static final Instant START = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant END = Instant.parse("2026-06-01T16:00:00Z");

    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID spaceId = UUID.randomUUID();

    private CheckOperatingUseCase checkOperating;
    private SpaceOccupancy spaceOccupancy;
    private ReservationQuoter quoter;

    @BeforeEach
    void setUp() {
        checkOperating = mock(CheckOperatingUseCase.class);
        spaceOccupancy = mock(SpaceOccupancy.class);
        when(checkOperating.check(any(), any(), any())).thenReturn(new OperatingCheck(true, null, "America/Lima"));
        when(spaceOccupancy.findOccupiedSpaceIds(any(), any(), any())).thenReturn(Set.of());
        quoter = new ReservationQuoter(checkOperating, spaceOccupancy, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void hourlyQuoteUsesTheSpaceRateAndTheParkingCurrency() {
        ReservationQuote quote = quoter.quote(parking(ParkingStatus.ACTIVE, ParkingPricing.of("USD", null, null, null)),
                space(SpaceStatus.AVAILABLE, "5.00", "40.00"), VehicleType.CAR, ReservationType.HOURLY, START, END);

        assertEquals(new BigDecimal("10.00"), quote.total());
        assertEquals("USD", quote.currency());
        assertEquals(new BigDecimal("5.00"), quote.terms().hourlyRate());
        assertEquals(new BigDecimal("40.00"), quote.terms().dailyRate());
        assertEquals("America/Lima", quote.terms().zone().getId());
        assertEquals(START, quote.startAt());
        assertEquals(END, quote.endAt());
    }

    @Test
    void hourlyReservationsAreChargedPerHourEvenAtNight() {
        ParkingPricing night = ParkingPricing.of("PEN", new BigDecimal("5"), LocalTime.of(20, 0), LocalTime.of(8, 0));
        // 20:00 a 08:00 en Lima son 01:00Z a 13:00Z del día siguiente.
        Instant nightStart = Instant.parse("2026-06-02T01:00:00Z");
        Instant nightEnd = Instant.parse("2026-06-02T13:00:00Z");

        ReservationQuote hourly = quoter.quote(parking(ParkingStatus.ACTIVE, night),
                space(SpaceStatus.AVAILABLE, "5.00", "40.00"), VehicleType.CAR, ReservationType.HOURLY, nightStart, nightEnd);
        ReservationQuote daily = quoter.quote(parking(ParkingStatus.ACTIVE, night),
                space(SpaceStatus.AVAILABLE, "5.00", "40.00"), VehicleType.CAR, ReservationType.DAILY, nightStart, nightEnd);

        // Por horas se cobra cada hora (12 x 5.00), también de noche; el paquete nocturno es de OVERNIGHT.
        assertEquals(new BigDecimal("60.00"), hourly.total());
        assertEquals(new BigDecimal("40.00"), daily.total());
        assertNull(daily.terms().nightPackage());
    }

    @Test
    void theStartMayBeSlightlyInThePastButNotMuch() {
        ParkingSpace space = space(SpaceStatus.AVAILABLE, "5.00", null);

        assertDoesNotThrow(() -> quote(space, NOW.minusSeconds(240), END));
        assertThrows(InvalidInputException.class, () -> quote(space, NOW.minusSeconds(360), END));
    }

    @Test
    void theIntervalMustBeOrdered() {
        ParkingSpace space = space(SpaceStatus.AVAILABLE, "5.00", null);

        assertThrows(InvalidInputException.class, () -> quote(space, END, START));
        assertThrows(InvalidInputException.class, () -> quote(space, START, START));
        assertThrows(InvalidInputException.class, () -> quote(space, null, END));
        assertThrows(InvalidInputException.class, () -> quote(space, START, null));
    }

    @Test
    void anInactiveParkingCannotBeReserved() {
        assertThrows(ParkingNotActiveException.class, () -> quoter.quote(
                parking(ParkingStatus.INACTIVE, ParkingPricing.standard()), space(SpaceStatus.AVAILABLE, "5.00", null),
                VehicleType.CAR, ReservationType.HOURLY, START, END));
    }

    @Test
    void aSpaceThatIsNotEnabledCannotBeReserved() {
        assertThrows(SpaceNotAvailableException.class, () -> quote(space(SpaceStatus.MAINTENANCE, "5.00", null), START, END));
        assertThrows(SpaceNotAvailableException.class, () -> quote(space(SpaceStatus.INACTIVE, "5.00", null), START, END));
    }

    @Test
    void theVehicleTypeMustMatchTheSpaceType() {
        assertThrows(InvalidInputException.class, () -> quoter.quote(
                parking(ParkingStatus.ACTIVE, ParkingPricing.standard()), space(SpaceStatus.AVAILABLE, "5.00", null),
                VehicleType.MOTORCYCLE, ReservationType.HOURLY, START, END));
    }

    @Test
    void theReservationTypeNeedsTheMatchingRate() {
        assertThrows(InvalidInputException.class, () -> quoter.quote(
                parking(ParkingStatus.ACTIVE, ParkingPricing.standard()), space(SpaceStatus.AVAILABLE, "5.00", null),
                VehicleType.CAR, ReservationType.DAILY, START, END));
    }

    @Test
    void aParkingThatDoesNotOperateTheWholeIntervalRejectsTheReservation() {
        when(checkOperating.check(any(), any(), any()))
                .thenReturn(new OperatingCheck(false, NotOperatingReason.OUTSIDE_HOURS, "America/Lima"));

        ParkingNotOperatingException error = assertThrows(ParkingNotOperatingException.class,
                () -> quote(space(SpaceStatus.AVAILABLE, "5.00", null), START, END));

        assertEquals(NotOperatingReason.OUTSIDE_HOURS, error.getReason());
    }

    @Test
    void aSpaceWithAnOverlappingReservationIsRejectedButAnotherSpaceIsNot() {
        when(spaceOccupancy.findOccupiedSpaceIds(parkingId, START, END)).thenReturn(Set.of(spaceId));

        assertThrows(SpaceNotAvailableException.class, () -> quote(space(SpaceStatus.AVAILABLE, "5.00", null), START, END));

        when(spaceOccupancy.findOccupiedSpaceIds(parkingId, START, END)).thenReturn(Set.of(UUID.randomUUID()));

        assertDoesNotThrow(() -> quote(space(SpaceStatus.AVAILABLE, "5.00", null), START, END));
    }

    private ReservationQuote quote(ParkingSpace space, Instant start, Instant end) {
        return quoter.quote(parking(ParkingStatus.ACTIVE, ParkingPricing.standard()), space,
                VehicleType.CAR, ReservationType.HOURLY, start, end);
    }

    private Parking parking(ParkingStatus status, ParkingPricing pricing) {
        return Parking.reconstitute(parkingId, companyId, "Sede", null, "Av. Principal 123", null, null, null,
                "America/Lima", status, pricing, Instant.now(), Instant.now());
    }

    private ParkingSpace space(SpaceStatus status, String hourly, String daily) {
        return ParkingSpace.reconstitute(spaceId, parkingId, "A1", null, SpaceType.CAR,
                hourly == null ? null : new BigDecimal(hourly), daily == null ? null : new BigDecimal(daily),
                status, Instant.now(), Instant.now());
    }
}
