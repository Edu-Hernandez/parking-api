package com.edu.parking_api.schedules.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Reemplaza el horario semanal completo. Los días que no se envían quedan cerrados.
 */
public class ReplaceWeeklyScheduleRequest {

    @NotEmpty(message = "El horario semanal debe incluir al menos un día")
    @Valid
    private List<DayScheduleRequest> days;

    public List<DayScheduleRequest> getDays() {
        return days;
    }

    public void setDays(List<DayScheduleRequest> days) {
        this.days = days;
    }
}
