package com.edu.parking_api.schedules.application.dto;

import com.edu.parking_api.schedules.domain.model.ScheduleRange;

import java.time.LocalTime;
import java.util.List;

/** Tramo tal como llega de la API; el dominio lo valida al convertirlo. */
public record RangeInput(LocalTime opensAt, LocalTime closesAt, boolean closesNextDay) {

    public ScheduleRange toDomain() {
        return new ScheduleRange(opensAt, closesAt, closesNextDay);
    }

    public static List<ScheduleRange> toDomain(List<RangeInput> inputs) {
        return inputs == null ? List.of() : inputs.stream().map(input -> input.toDomain()).toList();
    }
}
