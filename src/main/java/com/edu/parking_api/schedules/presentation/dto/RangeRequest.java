package com.edu.parking_api.schedules.presentation.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

/**
 * Un tramo de apertura. Horas en formato HH:mm, en la hora local del estacionamiento.
 * Si cierra al día siguiente, {@code closesNextDay} va en true y el cierre es igual o anterior a la apertura.
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo omite,
 * por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class RangeRequest {

    @NotNull(message = "La hora de apertura es obligatoria")
    private LocalTime opensAt;

    @NotNull(message = "La hora de cierre es obligatoria")
    private LocalTime closesAt;

    private boolean closesNextDay;

    public LocalTime getOpensAt() {
        return opensAt;
    }

    public void setOpensAt(LocalTime opensAt) {
        this.opensAt = opensAt;
    }

    public LocalTime getClosesAt() {
        return closesAt;
    }

    public void setClosesAt(LocalTime closesAt) {
        this.closesAt = closesAt;
    }

    public boolean isClosesNextDay() {
        return closesNextDay;
    }

    public void setClosesNextDay(boolean closesNextDay) {
        this.closesNextDay = closesNextDay;
    }
}
