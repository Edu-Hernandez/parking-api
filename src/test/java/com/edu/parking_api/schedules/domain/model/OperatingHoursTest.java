package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Calendario de referencia (diciembre de 2026): el jueves es el 24, el viernes 25,
 * el sábado 26, el domingo 27 y el lunes 28.
 */
class OperatingHoursTest {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final LocalDate THURSDAY = LocalDate.of(2026, 12, 24);

    // ---- Dentro, bordes y huecos ----

    @Test
    void intervalInsideARangeOperates() {
        assertOperates(splitWeek(), "2026-12-24T09:00", "2026-12-24T11:00");
    }

    @Test
    void intervalMayStartAtOpeningAndEndAtClosing() {
        assertOperates(splitWeek(), "2026-12-24T08:00", "2026-12-24T12:00");
        assertOperates(splitWeek(), "2026-12-24T14:00", "2026-12-24T20:00");
    }

    @Test
    void oneMinuteOutsideTheRangeDoesNotOperate() {
        assertNotOperates(splitWeek(), "2026-12-24T07:59", "2026-12-24T10:00", NotOperatingReason.OUTSIDE_HOURS);
        assertNotOperates(splitWeek(), "2026-12-24T10:00", "2026-12-24T12:01", NotOperatingReason.OUTSIDE_HOURS);
    }

    @Test
    void intervalCrossingTheGapBetweenRangesOperatesWhenEndpointsAreWithinHours() {
        assertOperates(splitWeek(), "2026-12-24T11:00", "2026-12-24T15:00");
        assertNotOperates(splitWeek(), "2026-12-24T12:30", "2026-12-24T13:30", NotOperatingReason.OUTSIDE_HOURS);
    }

    @Test
    void overnightStayAllowedWhenEntryAndExitAreWithinOperatingHours() {
        WeeklySchedule weekly = week(
                DaySchedule.open(DayOfWeek.TUESDAY, List.of(range(6, 23))),
                DaySchedule.open(DayOfWeek.WEDNESDAY, List.of(range(6, 23))));

        assertOperates(weekly, "2026-12-15T22:33", "2026-12-16T08:33");
        assertNotOperates(weekly, "2026-12-15T23:30", "2026-12-16T08:33", NotOperatingReason.OUTSIDE_HOURS);
        assertNotOperates(weekly, "2026-12-15T22:33", "2026-12-16T05:30", NotOperatingReason.OUTSIDE_HOURS);
    }

    @Test
    void touchingRangesAreMergedIntoOneContinuousWindow() {
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.THURSDAY, List.of(range(8, 12), range(12, 20))));

        assertOperates(weekly, "2026-12-24T10:00", "2026-12-24T18:00");
    }

    // ---- Días cerrados ----

    @Test
    void explicitlyClosedDayAndMissingDayAreBothClosed() {
        WeeklySchedule weekly = week(
                DaySchedule.open(DayOfWeek.THURSDAY, List.of(range(8, 20))),
                DaySchedule.closedDay(DayOfWeek.SUNDAY));

        assertNotOperates(weekly, "2026-12-27T10:00", "2026-12-27T12:00", NotOperatingReason.CLOSED_DAY);
        assertNotOperates(weekly, "2026-12-25T10:00", "2026-12-25T12:00", NotOperatingReason.CLOSED_DAY);
    }

    // ---- Horarios nocturnos ----

    @Test
    void nightRangeOperatesAcrossMidnight() {
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.FRIDAY, List.of(night(22, 4))));

        assertOperates(weekly, "2026-12-25T23:00", "2026-12-26T03:00");
        assertOperates(weekly, "2026-12-25T22:00", "2026-12-26T04:00");
        assertNotOperates(weekly, "2026-12-25T23:00", "2026-12-26T05:00", NotOperatingReason.CLOSED_DAY);
    }

    @Test
    void intervalStartingInsideTheSpillOfTheDayBeforeOperates() {
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.FRIDAY, List.of(night(22, 4))));

        assertOperates(weekly, "2026-12-26T01:00", "2026-12-26T02:00");
        assertNotOperates(weekly, "2026-12-26T04:00", "2026-12-26T05:00", NotOperatingReason.CLOSED_DAY);
    }

    @Test
    void nightRangeFollowedByAMorningRangeFormsOneWindow() {
        WeeklySchedule weekly = week(
                DaySchedule.open(DayOfWeek.FRIDAY, List.of(night(22, 4))),
                DaySchedule.open(DayOfWeek.SATURDAY, List.of(range(4, 20))));

        assertOperates(weekly, "2026-12-25T23:00", "2026-12-26T10:00");
    }

    @Test
    void sundayNightRangeSpillsIntoMonday() {
        WeeklySchedule weekly = week(
                DaySchedule.open(DayOfWeek.SUNDAY, List.of(night(22, 2))),
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(8, 12))));

        assertOperates(weekly, "2026-12-27T23:00", "2026-12-28T01:00");
        assertOperates(weekly, "2026-12-27T23:00", "2026-12-28T09:00");
        assertNotOperates(weekly, "2026-12-27T23:00", "2026-12-28T05:00", NotOperatingReason.OUTSIDE_HOURS);
    }

    @Test
    void twentyFourHourRangeOperatesAroundTheClock() {
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.THURSDAY, List.of(
                new ScheduleRange(LocalTime.MIDNIGHT, LocalTime.MIDNIGHT, true))));

        assertOperates(weekly, "2026-12-24T00:00", "2026-12-25T00:00");
        assertOperates(weekly, "2026-12-24T13:00", "2026-12-24T23:59");
        assertNotOperates(weekly, "2026-12-24T13:00", "2026-12-25T00:01", NotOperatingReason.CLOSED_DAY);
    }

    // ---- Zona horaria ----

    @Test
    void sameInstantsGiveDifferentAnswersInDifferentTimeZones() {
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.THURSDAY, List.of(range(8, 12))));
        Instant from = Instant.parse("2026-12-24T13:00:00Z");
        Instant to = Instant.parse("2026-12-24T15:00:00Z");

        // 13:00Z-15:00Z son las 08:00-10:00 en Lima y las 14:00-16:00 en Madrid.
        assertTrue(OperatingHours.check(LIMA, true, weekly, Map.of(), from, to).operating());

        OperatingResult madrid = OperatingHours.check(ZoneId.of("Europe/Madrid"), true, weekly, Map.of(), from, to);
        assertFalse(madrid.operating());
        assertEquals(NotOperatingReason.OUTSIDE_HOURS, madrid.reason());
    }

    @Test
    void localDateDependsOnTheZoneNotOnUtc() {
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.THURSDAY, List.of(range(8, 20))));

        // 2026-12-25T02:00Z ya es viernes en UTC, pero en Lima son las 21:00 del jueves.
        OperatingResult result = OperatingHours.check(LIMA, true, weekly, Map.of(),
                Instant.parse("2026-12-25T01:00:00Z"), Instant.parse("2026-12-25T02:00:00Z"));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.OUTSIDE_HOURS, result.reason());
    }

    @Test
    void daylightSavingTimeIsRespectedForANightRange() {
        // En Nueva York el 8 de marzo de 2026 los relojes saltan de 02:00 a 03:00: la noche dura 7 horas.
        ZoneId newYork = ZoneId.of("America/New_York");
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.SATURDAY, List.of(night(22, 6))));

        assertTrue(OperatingHours.check(newYork, true, weekly, Map.of(),
                Instant.parse("2026-03-08T03:00:00Z"), Instant.parse("2026-03-08T10:00:00Z")).operating());
        assertFalse(OperatingHours.check(newYork, true, weekly, Map.of(),
                Instant.parse("2026-03-08T03:00:00Z"), Instant.parse("2026-03-08T10:01:00Z")).operating());
    }

    // ---- Excepciones ----

    @Test
    void closedExceptionOverridesAnOpenDay() {
        Map<LocalDate, ScheduleException> exceptions = exceptions(
                new ScheduleException(THURSDAY, "Nochebuena", true, List.of()));

        OperatingResult result = check(splitWeek(), exceptions, "2026-12-24T09:00", "2026-12-24T11:00");

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.CLOSED_BY_EXCEPTION, result.reason());
    }

    @Test
    void exceptionWithItsOwnRangesReplacesTheWeeklyOnes() {
        Map<LocalDate, ScheduleException> exceptions = exceptions(
                new ScheduleException(THURSDAY, "Horario especial", false, List.of(range(8, 14))));

        // El horario semanal tiene un hueco de 12 a 14; la excepción lo cubre.
        assertTrue(check(splitWeek(), exceptions, "2026-12-24T09:00", "2026-12-24T13:00").operating());
        // Y lo que el horario semanal abría por la tarde ya no aplica.
        OperatingResult afternoon = check(splitWeek(), exceptions, "2026-12-24T18:00", "2026-12-24T19:00");
        assertFalse(afternoon.operating());
        assertEquals(NotOperatingReason.OUTSIDE_HOURS, afternoon.reason());
    }

    @Test
    void exceptionCanOpenADayThatIsNormallyClosed() {
        Map<LocalDate, ScheduleException> exceptions = exceptions(
                new ScheduleException(LocalDate.of(2026, 12, 27), "Evento", false, List.of(range(10, 14))));

        assertTrue(check(splitWeek(), exceptions, "2026-12-27T10:00", "2026-12-27T14:00").operating());
    }

    @Test
    void exceptionDoesNotCutTheSpillOfTheDayBefore() {
        // El tramo del viernes termina el sábado a las 04:00; cerrar el sábado no lo corta.
        WeeklySchedule weekly = week(DaySchedule.open(DayOfWeek.FRIDAY, List.of(night(22, 4))));
        Map<LocalDate, ScheduleException> exceptions = exceptions(
                new ScheduleException(LocalDate.of(2026, 12, 26), "Feriado", true, List.of()));

        assertTrue(check(weekly, exceptions, "2026-12-26T01:00", "2026-12-26T03:00").operating());
        // Para cortarlo se cierra el día en que abre.
        Map<LocalDate, ScheduleException> closeFriday = exceptions(
                new ScheduleException(LocalDate.of(2026, 12, 25), "Feriado", true, List.of()));
        OperatingResult result = check(weekly, closeFriday, "2026-12-26T01:00", "2026-12-26T03:00");
        assertFalse(result.operating());
    }

    @Test
    void exceptionMayBeANightRange() {
        Map<LocalDate, ScheduleException> exceptions = exceptions(
                new ScheduleException(THURSDAY, "Fiesta", false, List.of(night(22, 3))));

        assertTrue(check(splitWeek(), exceptions, "2026-12-24T23:00", "2026-12-25T02:00").operating());
    }

    @Test
    void exceptionsOfOtherDatesDoNotAffectTheInterval() {
        Map<LocalDate, ScheduleException> exceptions = exceptions(
                new ScheduleException(LocalDate.of(2026, 12, 31), "Fin de año", true, List.of()));

        assertTrue(check(splitWeek(), exceptions, "2026-12-24T09:00", "2026-12-24T11:00").operating());
    }

    // ---- Otros motivos ----

    @Test
    void inactiveParkingDoesNotOperate() {
        OperatingResult result = OperatingHours.check(LIMA, false, splitWeek(), Map.of(),
                local("2026-12-24T09:00"), local("2026-12-24T11:00"));

        assertEquals(NotOperatingReason.PARKING_INACTIVE, result.reason());
    }

    @Test
    void parkingWithoutScheduleDoesNotOperateEvenWithExceptions() {
        Map<LocalDate, ScheduleException> exceptions = exceptions(
                new ScheduleException(THURSDAY, null, false, List.of(range(8, 14))));

        OperatingResult result = OperatingHours.check(LIMA, true, WeeklySchedule.notConfigured(), exceptions,
                local("2026-12-24T09:00"), local("2026-12-24T11:00"));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.SCHEDULE_NOT_CONFIGURED, result.reason());
    }

    @Test
    void emptyOrReversedIntervalIsRejected() {
        assertThrows(InvalidInputException.class, () -> OperatingHours.check(LIMA, true, splitWeek(), Map.of(),
                local("2026-12-24T11:00"), local("2026-12-24T11:00")));
        assertThrows(InvalidInputException.class, () -> OperatingHours.check(LIMA, true, splitWeek(), Map.of(),
                local("2026-12-24T12:00"), local("2026-12-24T11:00")));
    }

    @Test
    void relevantDatesIncludeTheDayBeforeBecauseOfNightRanges() {
        Instant from = local("2026-12-24T01:00");
        Instant to = local("2026-12-26T03:00");

        assertEquals(LocalDate.of(2026, 12, 23), OperatingHours.firstRelevantDate(LIMA, from));
        assertEquals(LocalDate.of(2026, 12, 26), OperatingHours.lastRelevantDate(LIMA, to));
    }

    // ---- Ayudas ----

    // Lunes a viernes con turno partido: 08:00-12:00 y 14:00-20:00.
    private static WeeklySchedule splitWeek() {
        return WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.MONDAY, List.of(range(8, 12), range(14, 20))),
                DaySchedule.open(DayOfWeek.TUESDAY, List.of(range(8, 12), range(14, 20))),
                DaySchedule.open(DayOfWeek.WEDNESDAY, List.of(range(8, 12), range(14, 20))),
                DaySchedule.open(DayOfWeek.THURSDAY, List.of(range(8, 12), range(14, 20))),
                DaySchedule.open(DayOfWeek.FRIDAY, List.of(range(8, 12), range(14, 20)))));
    }

    private static WeeklySchedule week(DaySchedule... days) {
        return WeeklySchedule.of(List.of(days));
    }

    private static Map<LocalDate, ScheduleException> exceptions(ScheduleException... exceptions) {
        return java.util.Arrays.stream(exceptions)
                .collect(java.util.stream.Collectors.toMap(exception -> exception.date(), exception -> exception));
    }

    private static Instant local(String dateTime) {
        return LocalDateTime.parse(dateTime).atZone(LIMA).toInstant();
    }

    private static OperatingResult check(
            WeeklySchedule weekly, Map<LocalDate, ScheduleException> exceptions, String from, String to) {
        return OperatingHours.check(LIMA, true, weekly, exceptions, local(from), local(to));
    }

    private static void assertOperates(WeeklySchedule weekly, String from, String to) {
        OperatingResult result = check(weekly, Map.of(), from, to);
        assertTrue(result.operating(), "debía operar " + from + " a " + to + " pero fue " + result.reason());
        assertNull(result.reason());
    }

    private static void assertNotOperates(
            WeeklySchedule weekly, String from, String to, NotOperatingReason reason) {
        OperatingResult result = check(weekly, Map.of(), from, to);
        assertFalse(result.operating(), "no debía operar " + from + " a " + to);
        assertEquals(reason, result.reason());
    }

    private static ScheduleRange range(int openHour, int closeHour) {
        return new ScheduleRange(LocalTime.of(openHour, 0), LocalTime.of(closeHour, 0), false);
    }

    private static ScheduleRange night(int openHour, int closeHour) {
        return new ScheduleRange(LocalTime.of(openHour, 0), LocalTime.of(closeHour, 0), true);
    }
}
