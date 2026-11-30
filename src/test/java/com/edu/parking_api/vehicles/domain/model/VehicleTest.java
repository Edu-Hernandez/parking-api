package com.edu.parking_api.vehicles.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class VehicleTest {

    private final UUID userId = UUID.randomUUID();

    @Test
    void registerNormalizesDataAndKeepsTheOwner() {
        Vehicle vehicle = Vehicle.register(userId, " abc-123 ", VehicleType.SUV, "  Toyota ", " ", "Rojo");

        assertEquals(userId, vehicle.getUserId());
        assertEquals("ABC123", vehicle.getLicensePlate());
        assertEquals(VehicleType.SUV, vehicle.getVehicleType());
        assertEquals("Toyota", vehicle.getBrand());
        assertNull(vehicle.getModel());
        assertEquals("Rojo", vehicle.getColor());
        assertTrue(vehicle.isOwnedBy(userId));
        assertFalse(vehicle.isOwnedBy(UUID.randomUUID()));
    }

    @Test
    void plateWritingVariantsNormalizeToTheSameValue() {
        assertEquals("ABC123", Vehicle.normalizePlate("abc-123"));
        assertEquals("ABC123", Vehicle.normalizePlate("ABC 123"));
        assertEquals("ABC123", Vehicle.normalizePlate("  Abc123  "));
        assertEquals(Vehicle.normalizePlate("a1b-234"), Vehicle.normalizePlate("A1B 234"));
    }

    @Test
    void plateMustHaveBetween5And10LettersOrDigits() {
        assertEquals("ABCDE", Vehicle.normalizePlate("ABCDE"));
        assertEquals("ABCDEFGHIJ", Vehicle.normalizePlate("ABCDEFGHIJ"));
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate("ABCD"));
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate("ABCDEFGHIJK"));
    }

    @Test
    void plateRejectsOtherSymbolsAndAccents() {
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate("ABC_123"));
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate("ABC.123"));
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate("ÁBC123"));
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate("---   "));
    }

    @Test
    void plateIsRequired() {
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate(null));
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate(""));
        assertThrows(InvalidInputException.class, () -> Vehicle.normalizePlate("   "));
    }

    @Test
    void vehicleTypeIsRequired() {
        assertThrows(InvalidInputException.class,
                () -> Vehicle.register(userId, "ABC123", null, null, null, null));
    }

    @Test
    void optionalTextsAreLimited() {
        assertThrows(InvalidInputException.class,
                () -> Vehicle.register(userId, "ABC123", VehicleType.CAR, "x".repeat(101), null, null));
        assertThrows(InvalidInputException.class,
                () -> Vehicle.register(userId, "ABC123", VehicleType.CAR, null, "x".repeat(101), null));
        assertThrows(InvalidInputException.class,
                () -> Vehicle.register(userId, "ABC123", VehicleType.CAR, null, null, "x".repeat(51)));
        assertDoesNotThrow(
                () -> Vehicle.register(userId, "ABC123", VehicleType.CAR, "x".repeat(100), "x".repeat(100), "x".repeat(50)));
    }

    @Test
    void updateDetailsReplacesDataAndClearsMissingOptionals() {
        Vehicle vehicle = Vehicle.register(userId, "ABC123", VehicleType.CAR, "Toyota", "Yaris", "Rojo");

        vehicle.updateDetails("xyz-987", VehicleType.MOTORCYCLE, null, null, null);

        assertEquals("XYZ987", vehicle.getLicensePlate());
        assertEquals(VehicleType.MOTORCYCLE, vehicle.getVehicleType());
        assertNull(vehicle.getBrand());
        assertNull(vehicle.getModel());
        assertNull(vehicle.getColor());
    }

    @Test
    void invalidUpdateLeavesTheVehicleUntouched() {
        Vehicle vehicle = Vehicle.register(userId, "ABC123", VehicleType.CAR, "Toyota", null, null);

        assertThrows(InvalidInputException.class,
                () -> vehicle.updateDetails("no", VehicleType.MOTORCYCLE, "Honda", null, null));

        assertEquals("ABC123", vehicle.getLicensePlate());
        assertEquals(VehicleType.CAR, vehicle.getVehicleType());
        assertEquals("Toyota", vehicle.getBrand());
    }
}
