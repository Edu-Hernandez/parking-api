package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Decide si un estacionamiento opera de forma continua durante un intervalo.
 * <p>
 * Los tramos se expresan en la hora local del estacionamiento, así que el intervalo
 * (instantes) se compara contra ventanas convertidas con su zona horaria.
 * Para cada fecha local se usan los tramos de la excepción de esa fecha si existe y,
 * si no, los del día de la semana. Las ventanas contiguas se unen, de modo que un
 * intervalo que cruza un hueco entre tramos no opera, y uno que cruza el cambio de
 * día entre tramos pegados sí.
 */
public final class OperatingHours {

    private OperatingHours() {}

    /** Primera fecha local cuyos tramos pueden afectar al intervalo: el día anterior, por los nocturnos. */
    public static LocalDate firstRelevantDate(ZoneId zone, Instant from) {
        return from.atZone(zone).toLocalDate().minusDays(1);
    }

    public static LocalDate lastRelevantDate(ZoneId zone, Instant to) {
        return to.atZone(zone).toLocalDate();
    }

    /**
     * @param exceptions excepciones por fecha que cubren al menos desde {@link #firstRelevantDate}
     *                   hasta {@link #lastRelevantDate}
     * @param from       inicio del intervalo, inclusivo
     * @param to         fin del intervalo, exclusivo; puede coincidir con la hora de cierre
     */
    public static OperatingResult check(
            ZoneId zone,
            boolean parkingActive,
            WeeklySchedule weekly,
            Map<LocalDate, ScheduleException> exceptions,
            Instant from,
            Instant to) {
        if (!from.isBefore(to)) {
            throw new InvalidInputException("El inicio del intervalo debe ser anterior a su fin");
        }
        if (!parkingActive) {
            return OperatingResult.closed(NotOperatingReason.PARKING_INACTIVE);
        }
        if (!weekly.isConfigured()) {
            return OperatingResult.closed(NotOperatingReason.SCHEDULE_NOT_CONFIGURED);
        }

        List<Window> merged = merge(windows(zone, weekly, exceptions, from, to));

        // Valida que tanto el ingreso (from) como la salida (to) caigan dentro del horario de atención,
        // permitiendo que el vehículo permanezca estacionado durante las horas en que la cochera cierra (pernocta).
        boolean startCovered = false;
        for (Window window : merged) {
            if (!window.start().isAfter(from) && window.end().isAfter(from)) {
                startCovered = true;
                break;
            }
        }
        if (!startCovered) {
            return OperatingResult.closed(reasonAt(zone, weekly, exceptions, from));
        }

        boolean endCovered = false;
        for (Window window : merged) {
            if (!window.start().isAfter(to) && !window.end().isBefore(to)) {
                endCovered = true;
                break;
            }
        }
        if (!endCovered) {
            return OperatingResult.closed(reasonAt(zone, weekly, exceptions, to));
        }

        return OperatingResult.open();
    }

    private record Window(Instant start, Instant end) {}

    private static List<ScheduleRange> effectiveRanges(
            WeeklySchedule weekly, Map<LocalDate, ScheduleException> exceptions, LocalDate date) {
        ScheduleException exception = exceptions.get(date);
        return exception != null ? exception.ranges() : weekly.rangesFor(date.getDayOfWeek());
    }

    private static List<Window> windows(
            ZoneId zone,
            WeeklySchedule weekly,
            Map<LocalDate, ScheduleException> exceptions,
            Instant from,
            Instant to) {
        List<Window> windows = new ArrayList<>();
        LocalDate last = lastRelevantDate(zone, to);
        for (LocalDate date = firstRelevantDate(zone, from); !date.isAfter(last); date = date.plusDays(1)) {
            for (ScheduleRange range : effectiveRanges(weekly, exceptions, date)) {
                LocalDate closingDate = range.closesNextDay() ? date.plusDays(1) : date;
                Instant start = ZonedDateTime.of(date, range.opening(), zone).toInstant();
                Instant end = ZonedDateTime.of(closingDate, range.closing(), zone).toInstant();
                if (end.isAfter(start)) {
                    windows.add(new Window(start, end));
                }
            }
        }
        return windows;
    }

    // Ordena por inicio y une las ventanas que se solapan o se tocan.
    private static List<Window> merge(List<Window> windows) {
        List<Window> sorted = new ArrayList<>(windows);
        sorted.sort(Comparator.comparing(window -> window.start()));
        List<Window> merged = new ArrayList<>();
        for (Window window : sorted) {
            int lastIndex = merged.size() - 1;
            if (lastIndex >= 0 && !window.start().isAfter(merged.get(lastIndex).end())) {
                Window current = merged.get(lastIndex);
                if (window.end().isAfter(current.end())) {
                    merged.set(lastIndex, new Window(current.start(), window.end()));
                }
            } else {
                merged.add(window);
            }
        }
        return merged;
    }

    private static NotOperatingReason reasonAt(
            ZoneId zone,
            WeeklySchedule weekly,
            Map<LocalDate, ScheduleException> exceptions,
            Instant instant) {
        LocalDate date = instant.atZone(zone).toLocalDate();
        ScheduleException exception = exceptions.get(date);
        if (exception != null && exception.closed()) {
            return NotOperatingReason.CLOSED_BY_EXCEPTION;
        }
        if (effectiveRanges(weekly, exceptions, date).isEmpty()) {
            return NotOperatingReason.CLOSED_DAY;
        }
        return NotOperatingReason.OUTSIDE_HOURS;
    }
}
