package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WeeklyScheduleTest {

    @Test
    void splitDayWithTwoRangesIsAccepted() {
        WeeklySchedule schedule = WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(8, 12), range(14, 20)))));

        assertEquals(2, schedule.rangesFor(DayOfWeek.MONDAY).size());
        assertTrue(schedule.isConfigured());
    }

    @Test
    void rangesThatOnlyTouchAreAccepted() {
        assertDoesNotThrow(() -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(8, 12), range(12, 20))))));
    }

    @Test
    void overlappingRangesInTheSameDayAreRejected() {
        InvalidInputException error = assertThrows(InvalidInputException.class, () -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(8, 13), range(12, 20))))));

        assertTrue(error.getMessage().contains("lunes"), error.getMessage());
    }

    @Test
    void nightRangeOverlappingTheNextDayIsRejected() {
        // Viernes 22:00 -> sábado 04:00 choca con el sábado 02:00-06:00.
        assertThrows(InvalidInputException.class, () -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.FRIDAY, List.of(nightUntil(4))),
                DaySchedule.open(DayOfWeek.SATURDAY, List.of(range(2, 6))))));
    }

    @Test
    void nightRangeFollowedByARangeThatStartsWhenItEndsIsAccepted() {
        assertDoesNotThrow(() -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.FRIDAY, List.of(nightUntil(4))),
                DaySchedule.open(DayOfWeek.SATURDAY, List.of(range(4, 20))))));
    }

    @Test
    void sundayNightRangeWrapsAroundToMonday() {
        // Domingo 22:00 -> lunes 02:00 choca con el lunes 01:00-05:00 aunque la semana "termine" el domingo.
        assertThrows(InvalidInputException.class, () -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.SUNDAY, List.of(nightUntil(2))),
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(1, 5))))));

        assertDoesNotThrow(() -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.SUNDAY, List.of(nightUntil(2))),
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(2, 5))))));
    }

    @Test
    void twentyFourHourRangeCoversItsWholeDayAndEndsWhereTheNextDayStarts() {
        ScheduleRange allDay = new ScheduleRange(LocalTime.MIDNIGHT, LocalTime.MIDNIGHT, true);

        // Pisa cualquier otro tramo del mismo día...
        assertThrows(InvalidInputException.class, () -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.MONDAY, List.of(allDay, range(8, 10))))));
        // ...pero el día siguiente empieza justo cuando termina.
        assertDoesNotThrow(() -> WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.MONDAY, List.of(allDay)),
                DaySchedule.open(DayOfWeek.TUESDAY, List.of(range(0, 10))))));
        // Siete días de 24 horas cierran el círculo sin solaparse.
        assertDoesNotThrow(() -> WeeklySchedule.of(java.util.Arrays.stream(DayOfWeek.values())
                .map(day -> DaySchedule.open(day, List.of(allDay)))
                .toList()));
    }

    @Test
    void repeatedDayAndEmptyWeekAreRejected() {
        assertThrows(InvalidInputException.class, () -> WeeklySchedule.of(List.of(
                DaySchedule.closedDay(DayOfWeek.MONDAY),
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(8, 12))))));
        assertThrows(InvalidInputException.class, () -> WeeklySchedule.of(List.of()));
        assertThrows(InvalidInputException.class, () -> WeeklySchedule.of(null));
    }

    @Test
    void closedDayCannotHaveRangesAndOpenDayNeedsOne() {
        assertThrows(InvalidInputException.class,
                () -> new DaySchedule(DayOfWeek.MONDAY, true, List.of(range(8, 12))));
        assertThrows(InvalidInputException.class,
                () -> new DaySchedule(DayOfWeek.MONDAY, false, List.of()));
    }

    @Test
    void allDaysFillsMissingDaysAsClosed() {
        WeeklySchedule schedule = WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.WEDNESDAY, List.of(range(8, 12)))));

        List<DaySchedule> all = schedule.allDays();

        assertEquals(7, all.size());
        assertEquals(DayOfWeek.MONDAY, all.get(0).day());
        assertTrue(all.get(0).closed());
        assertFalse(all.get(2).closed());
        assertEquals(1, schedule.entries().size());
        assertTrue(schedule.rangesFor(DayOfWeek.MONDAY).isEmpty());
    }

    @Test
    void emptyWeekIsNotConfigured() {
        assertFalse(WeeklySchedule.notConfigured().isConfigured());
        assertEquals(7, WeeklySchedule.notConfigured().allDays().size());
    }

    @Test
    void dayConventionIsIsoOneToSeven() {
        assertEquals(DayOfWeek.MONDAY, DaySchedule.toDayOfWeek(1));
        assertEquals(DayOfWeek.SUNDAY, DaySchedule.toDayOfWeek(7));
        assertThrows(InvalidInputException.class, () -> DaySchedule.toDayOfWeek(0));
        assertThrows(InvalidInputException.class, () -> DaySchedule.toDayOfWeek(8));
    }

    private static ScheduleRange range(int openHour, int closeHour) {
        return new ScheduleRange(LocalTime.of(openHour, 0), LocalTime.of(closeHour, 0), false);
    }

    /** Tramo nocturno que abre a las 22:00 y cierra a {@code closeHour} del día siguiente. */
    private static ScheduleRange nightUntil(int closeHour) {
        return new ScheduleRange(LocalTime.of(22, 0), LocalTime.of(closeHour, 0), true);
    }
}
