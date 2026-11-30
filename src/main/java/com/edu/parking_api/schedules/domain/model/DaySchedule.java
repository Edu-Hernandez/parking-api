package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.time.DayOfWeek;
import java.util.List;

/**
 * Horario de un día de la semana: cerrado explícitamente o con uno o más tramos.
 * Los tramos son los que <b>abren</b> ese día; uno nocturno puede terminar al día siguiente.
 */
public record DaySchedule(DayOfWeek day, boolean closed, List<ScheduleRange> ranges) {

    public DaySchedule {
        if (day == null) {
            throw new InvalidInputException("El día de la semana es obligatorio");
        }
        ranges = ranges == null ? List.of() : List.copyOf(ranges);
        if (closed && !ranges.isEmpty()) {
            throw new InvalidInputException("Un día cerrado no puede tener tramos de apertura");
        }
        if (!closed && ranges.isEmpty()) {
            throw new InvalidInputException(
                    "Un día abierto necesita al menos un tramo; si no abre, márcalo como cerrado");
        }
    }

    public static DaySchedule closedDay(DayOfWeek day) {
        return new DaySchedule(day, true, List.of());
    }

    public static DaySchedule open(DayOfWeek day, List<ScheduleRange> ranges) {
        return new DaySchedule(day, false, ranges);
    }

    /** Convención ISO: 1 = lunes ... 7 = domingo. */
    public static DayOfWeek toDayOfWeek(int isoDay) {
        if (isoDay < 1 || isoDay > 7) {
            throw new InvalidInputException("El día de la semana debe estar entre 1 (lunes) y 7 (domingo)");
        }
        return DayOfWeek.of(isoDay);
    }
}
