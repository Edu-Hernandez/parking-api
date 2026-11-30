package com.edu.parking_api.vehicles.presentation.dto;

import com.edu.parking_api.vehicles.domain.model.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos editables de un vehículo, compartidos por el alta y la edición.
 * El dueño no viaja aquí: es siempre el usuario autenticado. El formato de la matrícula
 * lo valida el dominio, que también la normaliza.
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo omite,
 * por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class VehicleRequest {

    @NotBlank(message = "La matrícula es obligatoria")
    @Size(max = 20, message = "La matrícula no puede tener más de 20 caracteres")
    private String licensePlate;

    @NotNull(message = "El tipo de vehículo es obligatorio")
    private VehicleType vehicleType;

    @Size(max = 100, message = "La marca no puede tener más de 100 caracteres")
    private String brand;

    @Size(max = 100, message = "El modelo no puede tener más de 100 caracteres")
    private String model;

    @Size(max = 50, message = "El color no puede tener más de 50 caracteres")
    private String color;

    public String getLicensePlate() {
        return licensePlate;
    }

    public void setLicensePlate(String licensePlate) {
        this.licensePlate = licensePlate;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }
}
