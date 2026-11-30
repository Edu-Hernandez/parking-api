package com.edu.parking_api.spaces.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class ParkingSpace {

    static final int MAX_CODE_LENGTH = 50;
    static final int MAX_DESCRIPTION_LENGTH = 255;
    static final int RATE_SCALE = 2;

    // NUMERIC(10, 2): hasta 8 enteros y 2 decimales.
    private static final BigDecimal MAX_RATE = new BigDecimal("99999999.99");

    private UUID id;
    private UUID parkingId;
    private String code;
    private String description;
    private SpaceType spaceType;
    private BigDecimal hourlyRate;
    private BigDecimal dailyRate;
    private SpaceStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    private ParkingSpace() {}

    public static ParkingSpace register(
            UUID parkingId,
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate) {
        ParkingSpace space = new ParkingSpace();
        space.parkingId = Objects.requireNonNull(parkingId, "parkingId es obligatorio");
        space.applyDetails(code, description, spaceType, hourlyRate, dailyRate);
        space.status = SpaceStatus.AVAILABLE;
        return space;
    }

    public static ParkingSpace reconstitute(
            UUID id,
            UUID parkingId,
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate,
            SpaceStatus status,
            Instant createdAt,
            Instant updatedAt) {
        ParkingSpace space = new ParkingSpace();
        space.id = id;
        space.parkingId = parkingId;
        space.code = code;
        space.description = description;
        space.spaceType = spaceType;
        space.hourlyRate = hourlyRate;
        space.dailyRate = dailyRate;
        space.status = status;
        space.createdAt = createdAt;
        space.updatedAt = updatedAt;
        return space;
    }

    /** Reemplaza los datos editables; no toca el estado. Las tarifas opcionales en null se limpian. */
    public void updateDetails(
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate) {
        applyDetails(code, description, spaceType, hourlyRate, dailyRate);
    }

    /** Idempotente: cambia solo el estado administrativo. */
    public void changeStatus(SpaceStatus newStatus) {
        if (newStatus == null) {
            throw new InvalidInputException("El estado es obligatorio");
        }
        this.status = newStatus;
    }

    /** Forma canónica del código: sin espacios en los extremos y en mayúsculas. */
    public static String normalizeCode(String code) {
        String trimmed = normalizeOptionalText(code);
        if (trimmed == null) {
            throw new InvalidInputException("El código es obligatorio");
        }
        if (trimmed.length() > MAX_CODE_LENGTH) {
            throw new InvalidInputException("El código no puede tener más de " + MAX_CODE_LENGTH + " caracteres");
        }
        return trimmed.toUpperCase(Locale.ROOT);
    }

    private void applyDetails(
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate) {
        String validCode = normalizeCode(code);
        String validDescription = normalizeOptionalText(description);
        if (validDescription != null && validDescription.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidInputException(
                    "La descripción no puede tener más de " + MAX_DESCRIPTION_LENGTH + " caracteres");
        }
        if (spaceType == null) {
            throw new InvalidInputException("El tipo de espacio es obligatorio");
        }
        if (hourlyRate == null && dailyRate == null) {
            throw new InvalidInputException("Debe indicarse al menos una tarifa (por hora o por día)");
        }
        validateRate(hourlyRate, "La tarifa por hora");
        validateRate(dailyRate, "La tarifa por día");

        this.code = validCode;
        this.description = validDescription;
        this.spaceType = spaceType;
        this.hourlyRate = hourlyRate;
        this.dailyRate = dailyRate;
    }

    private static void validateRate(BigDecimal rate, String label) {
        if (rate == null) {
            return;
        }
        if (rate.signum() < 0) {
            throw new InvalidInputException(label + " no puede ser negativa");
        }
        if (rate.compareTo(MAX_RATE) > 0) {
            throw new InvalidInputException(label + " no puede superar " + MAX_RATE.toPlainString());
        }
        if (rate.stripTrailingZeros().scale() > RATE_SCALE) {
            throw new InvalidInputException(label + " admite hasta 2 decimales");
        }
    }

    private static String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public UUID getId() {
        return id;
    }

    public UUID getParkingId() {
        return parkingId;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public SpaceType getSpaceType() {
        return spaceType;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public SpaceStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
