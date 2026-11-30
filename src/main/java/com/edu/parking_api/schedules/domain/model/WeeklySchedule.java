package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Horario semanal de un estacionamiento. Un día sin entrada se trata como cerrado;
 * una semana sin ninguna entrada es un estacionamiento sin horario configurado.
 * <p>
 * Los tramos no pueden solaparse. Se comparan sobre la semana como un círculo:
 * un tramo nocturno del viernes invade el sábado y el del domingo invade el lunes.
 */
public final class WeeklySchedule {

    private static final int WEEK_MINUTES = 7 * ScheduleRange.MINUTES_PER_DAY;

    private static final WeeklySchedule NOT_CONFIGURED = new WeeklySchedule(new EnumMap<>(DayOfWeek.class));

    private final Map<DayOfWeek, DaySchedule> days;

    private WeeklySchedule(Map<DayOfWeek, DaySchedule> days) {
        this.days = days;
    }

    /** Semana sin ninguna entrada: no hay horario configurado. */
    public static WeeklySchedule notConfigured() {
        return NOT_CONFIGURED;
    }

    public static WeeklySchedule of(List<DaySchedule> daySchedules) {
        if (daySchedules == null || daySchedules.isEmpty()) {
            throw new InvalidInputException("El horario semanal debe incluir al menos un día");
        }
        Map<DayOfWeek, DaySchedule> byDay = new EnumMap<>(DayOfWeek.class);
        for (DaySchedule schedule : daySchedules) {
            if (byDay.put(schedule.day(), schedule) != null) {
                throw new InvalidInputException("El día " + dayName(schedule.day()) + " está repetido");
            }
        }
        validateNoOverlap(byDay);
        return new WeeklySchedule(byDay);
    }

    public boolean isConfigured() {
        return !days.isEmpty();
    }

    /** Tramos que abren ese día; vacío si está cerrado o no figura. */
    public List<ScheduleRange> rangesFor(DayOfWeek day) {
        DaySchedule schedule = days.get(day);
        return schedule == null ? List.of() : schedule.ranges();
    }

    /** Solo los días que figuran, en orden de lunes a domingo. */
    public List<DaySchedule> entries() {
        return List.copyOf(days.values());
    }

    /** Los siete días en orden, con los que no figuran como cerrados. */
    public List<DaySchedule> allDays() {
        List<DaySchedule> all = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            all.add(days.getOrDefault(day, DaySchedule.closedDay(day)));
        }
        return all;
    }

    private record Placed(DayOfWeek day, ScheduleRange range, int start, int end) {}

    private static void validateNoOverlap(Map<DayOfWeek, DaySchedule> byDay) {
        List<Placed> placed = new ArrayList<>();
        for (DaySchedule schedule : byDay.values()) {
            int dayStart = (schedule.day().getValue() - 1) * ScheduleRange.MINUTES_PER_DAY;
            for (ScheduleRange range : schedule.ranges()) {
                int start = dayStart + range.openingMinute();
                placed.add(new Placed(schedule.day(), range, start, start + range.durationMinutes()));
            }
        }
        for (int i = 0; i < placed.size(); i++) {
            for (int j = i + 1; j < placed.size(); j++) {
                Placed a = placed.get(i);
                Placed b = placed.get(j);
                // b también se prueba una semana antes y una después: cubre el desborde domingo -> lunes.
                for (int shift : new int[] {0, WEEK_MINUTES, -WEEK_MINUTES}) {
                    if (ScheduleRange.overlap(a.start(), a.end(), b.start() + shift, b.end() + shift)) {
                        throw new InvalidInputException("Los tramos " + a.range() + " del "
                                + dayName(a.day()) + " y " + b.range() + " del " + dayName(b.day())
                                + " se solapan");
                    }
                }
            }
        }
    }

    private static String dayName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, Locale.of("es"));
    }
}
