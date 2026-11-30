package com.edu.parking_api.parkings.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ParkingPricingTest {

    private static final LocalTime EIGHT_PM = LocalTime.of(20, 0);
    private static final LocalTime EIGHT_AM = LocalTime.of(8, 0);

    // ---- Moneda ----

    @Test
    void standardPricingIsPeruvianSolesWithoutNightPackage() {
        ParkingPricing pricing = ParkingPricing.standard();

        assertEquals("PEN", pricing.currency());
        assertFalse(pricing.hasNightPackage());
    }

    @Test
    void currencyIsNormalizedAndMustBeAnIsoCode() {
        assertEquals("USD", ParkingPricing.of(" usd ", null, null, null).currency());
        assertThrows(InvalidInputException.class, () -> ParkingPricing.of("XYZ", null, null, null));
        assertThrows(InvalidInputException.class, () -> ParkingPricing.of("PE", null, null, null));
        assertThrows(InvalidInputException.class, () -> ParkingPricing.of("  ", null, null, null));
        assertThrows(InvalidInputException.class, () -> ParkingPricing.of(null, null, null, null));
    }

    // ---- Paquete nocturno: todo o nada ----

    @Test
    void thePackageNeedsTheRateTheStartAndTheEndTogether() {
        ParkingPricing full = ParkingPricing.of("PEN", new BigDecimal("5"), EIGHT_PM, EIGHT_AM);

        assertTrue(full.hasNightPackage());
        assertEquals(new BigDecimal("5.00"), full.nightPackage().rate());
        assertThrows(InvalidInputException.class, () -> ParkingPricing.of("PEN", new BigDecimal("5"), null, null));
        assertThrows(InvalidInputException.class, () -> ParkingPricing.of("PEN", null, EIGHT_PM, EIGHT_AM));
        assertThrows(InvalidInputException.class, () -> ParkingPricing.of("PEN", new BigDecimal("5"), EIGHT_PM, null));
    }

    @Test
    void thePackageValidatesRateAndHours() {
        assertThrows(InvalidInputException.class, () -> new NightPackage(new BigDecimal("-1"), EIGHT_PM, EIGHT_AM));
        assertThrows(InvalidInputException.class, () -> new NightPackage(new BigDecimal("5.123"), EIGHT_PM, EIGHT_AM));
        assertThrows(InvalidInputException.class, () -> new NightPackage(new BigDecimal("100000000"), EIGHT_PM, EIGHT_AM));
        assertThrows(InvalidInputException.class, () -> new NightPackage(new BigDecimal("5"), EIGHT_PM, EIGHT_PM));
        assertThrows(InvalidInputException.class,
                () -> new NightPackage(new BigDecimal("5"), LocalTime.of(20, 0, 30), EIGHT_AM));
        assertDoesNotThrow(() -> new NightPackage(BigDecimal.ZERO, EIGHT_PM, EIGHT_AM));
    }

    // ---- Ventana ----

    @Test
    void aWindowThatCrossesMidnightBelongsToTheDayItStarted() {
        NightPackage night = new NightPackage(new BigDecimal("5"), EIGHT_PM, EIGHT_AM);
        LocalDate monday = LocalDate.of(2026, 6, 1);

        assertTrue(night.crossesMidnight());
        assertEquals(Optional.of(monday), night.windowStartDate(LocalDateTime.of(2026, 6, 1, 20, 0)));
        assertEquals(Optional.of(monday), night.windowStartDate(LocalDateTime.of(2026, 6, 1, 23, 59)));
        assertEquals(Optional.of(monday), night.windowStartDate(LocalDateTime.of(2026, 6, 2, 0, 0)));
        assertEquals(Optional.of(monday), night.windowStartDate(LocalDateTime.of(2026, 6, 2, 7, 59)));
        assertEquals(Optional.empty(), night.windowStartDate(LocalDateTime.of(2026, 6, 2, 8, 0)));
        assertEquals(Optional.empty(), night.windowStartDate(LocalDateTime.of(2026, 6, 1, 19, 59)));
    }

    @Test
    void aSameDayWindowIncludesItsStartAndExcludesItsEnd() {
        NightPackage early = new NightPackage(new BigDecimal("3"), LocalTime.of(1, 0), LocalTime.of(6, 0));
        LocalDate day = LocalDate.of(2026, 6, 2);

        assertFalse(early.crossesMidnight());
        assertEquals(Optional.of(day), early.windowStartDate(LocalDateTime.of(2026, 6, 2, 1, 0)));
        assertEquals(Optional.of(day), early.windowStartDate(LocalDateTime.of(2026, 6, 2, 5, 59)));
        assertEquals(Optional.empty(), early.windowStartDate(LocalDateTime.of(2026, 6, 2, 6, 0)));
        assertEquals(Optional.empty(), early.windowStartDate(LocalDateTime.of(2026, 6, 2, 0, 59)));
    }

    // ---- En el estacionamiento ----

    @Test
    void aNewParkingStartsWithStandardPricing() {
        Parking parking = Parking.register(java.util.UUID.randomUUID(), "Sede", null, "Av. 1", null, null, null, null);

        assertEquals(ParkingPricing.standard(), parking.getPricing());
    }

    @Test
    void updatePricingReplacesTheConfigurationAndCanRemoveThePackage() {
        Parking parking = Parking.register(java.util.UUID.randomUUID(), "Sede", null, "Av. 1", null, null, null, null);

        parking.updatePricing("usd", new BigDecimal("5"), EIGHT_PM, EIGHT_AM);
        assertEquals("USD", parking.getPricing().currency());
        assertTrue(parking.getPricing().hasNightPackage());

        parking.updatePricing("PEN", null, null, null);
        assertEquals("PEN", parking.getPricing().currency());
        assertFalse(parking.getPricing().hasNightPackage());
    }

    @Test
    void anInvalidPricingUpdateLeavesTheOldOneUntouched() {
        Parking parking = Parking.register(java.util.UUID.randomUUID(), "Sede", null, "Av. 1", null, null, null, null);
        parking.updatePricing("USD", new BigDecimal("5"), EIGHT_PM, EIGHT_AM);

        assertThrows(InvalidInputException.class,
                () -> parking.updatePricing("PEN", new BigDecimal("5"), EIGHT_PM, EIGHT_PM));

        assertEquals("USD", parking.getPricing().currency());
        assertTrue(parking.getPricing().hasNightPackage());
    }
}
