package com.edu.parking_api.vehicles.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public class Vehicle {

    static final int MIN_PLATE_LENGTH = 5;
    static final int MAX_PLATE_LENGTH = 10;
    static final int MAX_BRAND_LENGTH = 100;
    static final int MAX_MODEL_LENGTH = 100;
    static final int MAX_COLOR_LENGTH = 50;

    // Regla de matrícula del producto: 5 a 10 letras o números, sin separadores.
    private static final Pattern PLATE_PATTERN =
            Pattern.compile("^[A-Z0-9]{" + MIN_PLATE_LENGTH + "," + MAX_PLATE_LENGTH + "}$");

    private UUID id;
    // Dueño: un usuario (autoservicio) o un cliente de una empresa (mostrador), nunca ambos.
    private UUID userId;
    private UUID customerId;
    private UUID companyId;
    private String licensePlate;
    private VehicleType vehicleType;
    private String brand;
    private String model;
    private String color;
    private Instant createdAt;

    private Vehicle() {}

    public static Vehicle register(
            UUID userId,
            String licensePlate,
            VehicleType vehicleType,
            String brand,
            String model,
            String color) {
        Vehicle vehicle = new Vehicle();
        vehicle.userId = Objects.requireNonNull(userId, "userId es obligatorio");
        vehicle.applyDetails(licensePlate, vehicleType, brand, model, color);
        return vehicle;
    }

    /** Vehículo de un cliente de mostrador. La placa es única dentro de la empresa del cliente. */
    public static Vehicle registerForCustomer(
            UUID customerId,
            UUID companyId,
            String licensePlate,
            VehicleType vehicleType,
            String brand,
            String model,
            String color) {
        Vehicle vehicle = new Vehicle();
        vehicle.customerId = Objects.requireNonNull(customerId, "customerId es obligatorio");
        vehicle.companyId = Objects.requireNonNull(companyId, "companyId es obligatorio");
        vehicle.applyDetails(licensePlate, vehicleType, brand, model, color);
        return vehicle;
    }

    public static Vehicle reconstitute(
            UUID id,
            UUID userId,
            UUID customerId,
            UUID companyId,
            String licensePlate,
            VehicleType vehicleType,
            String brand,
            String model,
            String color,
            Instant createdAt) {
        Vehicle vehicle = new Vehicle();
        vehicle.id = id;
        vehicle.userId = userId;
        vehicle.customerId = customerId;
        vehicle.companyId = companyId;
        vehicle.licensePlate = licensePlate;
        vehicle.vehicleType = vehicleType;
        vehicle.brand = brand;
        vehicle.model = model;
        vehicle.color = color;
        vehicle.createdAt = createdAt;
        return vehicle;
    }

    /** Reemplaza los datos editables. Marca, modelo y color en null se limpian. */
    public void updateDetails(
            String licensePlate,
            VehicleType vehicleType,
            String brand,
            String model,
            String color) {
        applyDetails(licensePlate, vehicleType, brand, model, color);
    }

    public boolean isOwnedBy(UUID candidateUserId) {
        return userId != null && userId.equals(candidateUserId);
    }

    public boolean isOwnedByCustomer(UUID candidateCustomerId) {
        return customerId != null && customerId.equals(candidateCustomerId);
    }

    /**
     * Forma canónica de la matrícula: sin espacios ni guiones y en mayúsculas.
     * Es la única forma que se guarda y se compara, así "abc-123" y "ABC 123" son la misma placa.
     */
    public static String normalizePlate(String licensePlate) {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new InvalidInputException("La matrícula es obligatoria");
        }
        String normalized = licensePlate.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        if (!PLATE_PATTERN.matcher(normalized).matches()) {
            throw new InvalidInputException(
                    "La matrícula debe tener entre " + MIN_PLATE_LENGTH + " y " + MAX_PLATE_LENGTH
                            + " letras o números, sin otros símbolos");
        }
        return normalized;
    }

    private void applyDetails(
            String licensePlate,
            VehicleType vehicleType,
            String brand,
            String model,
            String color) {
        String validPlate = normalizePlate(licensePlate);
        if (vehicleType == null) {
            throw new InvalidInputException("El tipo de vehículo es obligatorio");
        }
        String validBrand = optionalText(brand, MAX_BRAND_LENGTH, "La marca");
        String validModel = optionalText(model, MAX_MODEL_LENGTH, "El modelo");
        String validColor = optionalText(color, MAX_COLOR_LENGTH, "El color");

        this.licensePlate = validPlate;
        this.vehicleType = vehicleType;
        this.brand = validBrand;
        this.model = validModel;
        this.color = validColor;
    }

    private static String optionalText(String value, int maxLength, String label) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw new InvalidInputException(label + " no puede tener más de " + maxLength + " caracteres");
        }
        return trimmed;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getColor() {
        return color;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
