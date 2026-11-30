package com.edu.parking_api.schedules.presentation.dto;

import com.edu.parking_api.schedules.domain.model.NotOperatingReason;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Formatos JSON de salida del módulo de horarios. Las horas salen como texto HH:mm.
 */
public final class ScheduleResponses {

    private ScheduleResponses() {}

    public record RangeResponse(String opensAt, String closesAt, boolean closesNextDay) {}

    public record DayScheduleResponse(int dayOfWeek, DayOfWeek day, boolean closed, List<RangeResponse> ranges) {}

    /** {@code configured} es false si no hay ningún horario: los siete días salen cerrados. */
    public record WeeklyScheduleResponse(boolean configured, List<DayScheduleResponse> days) {}

    public record ScheduleExceptionResponse(
            LocalDate date, String reason, boolean closed, List<RangeResponse> ranges) {}

    /** {@code reason} es null si opera. {@code from} y {@code to} repiten el intervalo consultado. */
    public record OperatingResponse(
            boolean operating, NotOperatingReason reason, String timezone, Instant from, Instant to) {}
}
