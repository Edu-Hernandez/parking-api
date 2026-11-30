package com.edu.parking_api.spaces.presentation.dto;

import com.edu.parking_api.spaces.domain.model.SpaceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Datos editables de un espacio, compartidos por el alta y la edición.
 * La empresa y el estacionamiento no viajan aquí: salen de la ruta. El estado tampoco:
 * se cambia aparte. Que haya al menos una tarifa lo valida el dominio.
 */
public abstract class SpaceDetailsRequest {

    @NotBlank(message = "El código es obligatorio")
    @Size(max = 50, message = "El código no puede tener más de 50 caracteres")
    private String code;

    @Size(max = 255, message = "La descripción no puede tener más de 255 caracteres")
    private String description;

    @NotNull(message = "El tipo de espacio es obligatorio")
    private SpaceType spaceType;

    @DecimalMin(value = "0", message = "La tarifa por hora no puede ser negativa")
    @Digits(integer = 8, fraction = 2, message = "La tarifa por hora admite hasta 8 enteros y 2 decimales")
    private BigDecimal hourlyRate;

    @DecimalMin(value = "0", message = "La tarifa por día no puede ser negativa")
    @Digits(integer = 8, fraction = 2, message = "La tarifa por día admite hasta 8 enteros y 2 decimales")
    private BigDecimal dailyRate;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public SpaceType getSpaceType() {
        return spaceType;
    }

    public void setSpaceType(SpaceType spaceType) {
        this.spaceType = spaceType;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        this.dailyRate = dailyRate;
    }
}
