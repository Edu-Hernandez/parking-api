package com.edu.parking_api.parkings.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Configuración de tarifas. {@code nightPackage} en null deja al estacionamiento sin paquete nocturno.
 * Las horas son locales del estacionamiento, en formato HH:mm; si el fin es menor que el inicio,
 * la ventana cruza la medianoche (20:00 a 08:00).
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo omite,
 * por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class UpdateParkingPricingRequest {

    @NotBlank(message = "La moneda es obligatoria")
    @Size(min = 3, max = 3, message = "La moneda es un código de 3 letras, por ejemplo PEN")
    private String currency;

    @Valid
    private NightPackageRequest nightPackage;

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public NightPackageRequest getNightPackage() {
        return nightPackage;
    }

    public void setNightPackage(NightPackageRequest nightPackage) {
        this.nightPackage = nightPackage;
    }

    @SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
    public static class NightPackageRequest {

        @NotNull(message = "La tarifa del paquete nocturno es obligatoria")
        @DecimalMin(value = "0", message = "La tarifa del paquete nocturno no puede ser negativa")
        @Digits(integer = 8, fraction = 2, message = "La tarifa admite hasta 8 enteros y 2 decimales")
        private BigDecimal rate;

        @NotNull(message = "La hora de inicio del paquete nocturno es obligatoria")
        private LocalTime startsAt;

        @NotNull(message = "La hora de fin del paquete nocturno es obligatoria")
        private LocalTime endsAt;

        public BigDecimal getRate() {
            return rate;
        }

        public void setRate(BigDecimal rate) {
            this.rate = rate;
        }

        public LocalTime getStartsAt() {
            return startsAt;
        }

        public void setStartsAt(LocalTime startsAt) {
            this.startsAt = startsAt;
        }

        public LocalTime getEndsAt() {
            return endsAt;
        }

        public void setEndsAt(LocalTime endsAt) {
            this.endsAt = endsAt;
        }
    }
}
