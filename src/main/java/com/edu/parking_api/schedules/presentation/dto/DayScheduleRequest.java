package com.edu.parking_api.schedules.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Horario de un día. {@code dayOfWeek} es ISO: 1 = lunes ... 7 = domingo.
 * Un día cerrado va con {@code closed = true} y sin tramos; uno abierto necesita al menos un tramo.
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo omite,
 * por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class DayScheduleRequest {

    @NotNull(message = "El día de la semana es obligatorio")
    @Min(value = 1, message = "El día de la semana debe estar entre 1 (lunes) y 7 (domingo)")
    @Max(value = 7, message = "El día de la semana debe estar entre 1 (lunes) y 7 (domingo)")
    private Integer dayOfWeek;

    private boolean closed;

    @Valid
    private List<RangeRequest> ranges = new ArrayList<>();

    public Integer getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(Integer dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }

    public List<RangeRequest> getRanges() {
        return ranges;
    }

    public void setRanges(List<RangeRequest> ranges) {
        this.ranges = ranges;
    }
}
