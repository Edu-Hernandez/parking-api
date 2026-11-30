package com.edu.parking_api.schedules.application.dto;

import java.util.List;

/** Horario de un día tal como llega de la API. {@code dayOfWeek} es ISO: 1 = lunes ... 7 = domingo. */
public record DayInput(int dayOfWeek, boolean closed, List<RangeInput> ranges) {}
