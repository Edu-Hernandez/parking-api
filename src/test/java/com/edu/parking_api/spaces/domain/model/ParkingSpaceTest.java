package com.edu.parking_api.spaces.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ParkingSpaceTest {

    private final UUID parkingId = UUID.randomUUID();

    @Test
    void registerNormalizesDataAndStartsAvailable() {
        ParkingSpace space = ParkingSpace.register(parkingId, "  a-01 ", "  ", SpaceType.SUV,
                new BigDecimal("5.50"), null);

        assertEquals(parkingId, space.getParkingId());
        assertEquals("A-01", space.getCode());
        assertNull(space.getDescription());
        assertEquals(SpaceType.SUV, space.getSpaceType());
        assertEquals(SpaceStatus.AVAILABLE, space.getStatus());
        assertNull(space.getDailyRate());
    }

    @Test
    void codeIsRequiredAndLimitedTo50Characters() {
        assertThrows(InvalidInputException.class, () -> register(null, SpaceType.CAR, "1", null));
        assertThrows(InvalidInputException.class, () -> register("   ", SpaceType.CAR, "1", null));
        assertThrows(InvalidInputException.class, () -> register("A".repeat(51), SpaceType.CAR, "1", null));
        assertEquals("A".repeat(50), register("a".repeat(50), SpaceType.CAR, "1", null).getCode());
    }

    @Test
    void codesDifferingOnlyByCaseOrSpacesNormalizeToTheSameValue() {
        assertEquals(ParkingSpace.normalizeCode("a-1"), ParkingSpace.normalizeCode(" A-1 "));
    }

    @Test
    void descriptionIsLimitedTo255Characters() {
        assertThrows(InvalidInputException.class, () -> ParkingSpace.register(
                parkingId, "A1", "x".repeat(256), SpaceType.CAR, BigDecimal.ONE, null));
    }

    @Test
    void spaceTypeIsRequired() {
        assertThrows(InvalidInputException.class, () -> register("A1", null, "1", null));
    }

    @Test
    void atLeastOneRateIsRequired() {
        assertThrows(InvalidInputException.class, () -> register("A1", SpaceType.CAR, null, null));
        assertNotNull(register("A1", SpaceType.CAR, null, "20").getDailyRate());
        assertNotNull(register("A1", SpaceType.CAR, "5", null).getHourlyRate());
    }

    @Test
    void ratesCannotBeNegativeButMayBeZero() {
        assertThrows(InvalidInputException.class, () -> register("A1", SpaceType.CAR, "-0.01", null));
        assertThrows(InvalidInputException.class, () -> register("A1", SpaceType.CAR, "5", "-1"));
        assertEquals(0, register("A1", SpaceType.CAR, "0", null).getHourlyRate().signum());
    }

    @Test
    void ratesAdmitAtMostTwoDecimalsAndEightIntegerDigits() {
        assertThrows(InvalidInputException.class, () -> register("A1", SpaceType.CAR, "5.123", null));
        assertThrows(InvalidInputException.class, () -> register("A1", SpaceType.CAR, "100000000", null));
        assertNotNull(register("A1", SpaceType.CAR, "5.100", null));
        assertNotNull(register("A1", SpaceType.CAR, "99999999.99", null));
    }

    @Test
    void updateDetailsReplacesDataAndKeepsStatus() {
        ParkingSpace space = register("A1", SpaceType.CAR, "5", "20");
        space.changeStatus(SpaceStatus.MAINTENANCE);

        space.updateDetails(" b2 ", "Techada", SpaceType.MOTORCYCLE, null, new BigDecimal("15"));

        assertEquals("B2", space.getCode());
        assertEquals("Techada", space.getDescription());
        assertEquals(SpaceType.MOTORCYCLE, space.getSpaceType());
        assertNull(space.getHourlyRate());
        assertEquals(new BigDecimal("15"), space.getDailyRate());
        assertEquals(SpaceStatus.MAINTENANCE, space.getStatus());
    }

    @Test
    void failedUpdateLeavesTheSpaceUnchanged() {
        ParkingSpace space = register("A1", SpaceType.CAR, "5", null);

        assertThrows(InvalidInputException.class,
                () -> space.updateDetails("B2", null, SpaceType.SUV, null, null));

        assertEquals("A1", space.getCode());
        assertEquals(SpaceType.CAR, space.getSpaceType());
    }

    @Test
    void changeStatusIsIdempotentAndRequiresAStatus() {
        ParkingSpace space = register("A1", SpaceType.CAR, "5", null);

        space.changeStatus(SpaceStatus.INACTIVE);
        space.changeStatus(SpaceStatus.INACTIVE);
        assertEquals(SpaceStatus.INACTIVE, space.getStatus());

        space.changeStatus(SpaceStatus.AVAILABLE);
        assertEquals(SpaceStatus.AVAILABLE, space.getStatus());
        assertThrows(InvalidInputException.class, () -> space.changeStatus(null));
    }

    private ParkingSpace register(String code, SpaceType type, String hourly, String daily) {
        return ParkingSpace.register(parkingId, code, null, type,
                hourly == null ? null : new BigDecimal(hourly),
                daily == null ? null : new BigDecimal(daily));
    }
}
