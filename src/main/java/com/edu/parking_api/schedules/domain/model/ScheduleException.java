package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Excepción de una fecha concreta (feriado o cierre puntual). Reemplaza a los tramos
 * que abren ese día en el horario semanal; no altera lo que arrastra el día anterior.
 * Puede cerrar el día o traer sus propios tramos, que no pueden solaparse.
 */
public record ScheduleException(LocalDate date, String reason, boolean closed, List<ScheduleRange> ranges) {

    static final int MAX_REASON_LENGTH = 255;

    public ScheduleException {
        if (date == null) {
            throw new InvalidInputException("La fecha de la excepción es obligatoria");
        }
        reason = normalizeReason(reason);
        ranges = ranges == null ? List.of() : List.copyOf(ranges);
        if (closed && !ranges.isEmpty()) {
            throw new InvalidInputException("Una excepción de cierre no puede traer tramos de apertura");
        }
        if (!closed && ranges.isEmpty()) {
            throw new InvalidInputException(
                    "Una excepción necesita al menos un tramo; si el día no abre, márcala como cerrada");
        }
        validateNoOverlap(ranges);
    }

    private static String normalizeReason(String reason) {
        if (reason == null) {
            return null;
        }
        String trimmed = reason.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_REASON_LENGTH) {
            throw new InvalidInputException("El motivo no puede tener más de " + MAX_REASON_LENGTH + " caracteres");
        }
        return trimmed;
    }

    private static void validateNoOverlap(List<ScheduleRange> ranges) {
        List<int[]> placed = new ArrayList<>();
        for (ScheduleRange range : ranges) {
            int start = range.openingMinute();
            placed.add(new int[] {start, start + range.durationMinutes()});
        }
        for (int i = 0; i < placed.size(); i++) {
            for (int j = i + 1; j < placed.size(); j++) {
                if (ScheduleRange.overlap(placed.get(i)[0], placed.get(i)[1], placed.get(j)[0], placed.get(j)[1])) {
                    throw new InvalidInputException("Los tramos " + ranges.get(i) + " y " + ranges.get(j)
                            + " de la excepción se solapan");
                }
            }
        }
    }
}
