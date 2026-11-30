package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleRangeTest {

    @Test
    void sameDayRangeKeepsItsDuration() {
        ScheduleRange range = new ScheduleRange(LocalTime.of(8, 0), LocalTime.of(12, 30), false);

        assertEquals(8 * 60, range.openingMinute());
        assertEquals(4 * 60 + 30, range.durationMinutes());
    }

    @Test
    void nightRangeClosesTheNextDay() {
        ScheduleRange range = new ScheduleRange(LocalTime.of(22, 0), LocalTime.of(4, 0), true);

        assertEquals(6 * 60, range.durationMinutes());
    }

    @Test
    void sameOpeningAndClosingWithNextDayIsTwentyFourHours() {
        ScheduleRange range = new ScheduleRange(LocalTime.MIDNIGHT, LocalTime.MIDNIGHT, true);

        assertEquals(24 * 60, range.durationMinutes());
    }

    @Test
    void closingBeforeOpeningWithoutNextDayIsRejected() {
        assertThrows(InvalidInputException.class,
                () -> new ScheduleRange(LocalTime.of(22, 0), LocalTime.of(4, 0), false));
    }

    @Test
    void equalTimesWithoutNextDayAreRejected() {
        assertThrows(InvalidInputException.class,
                () -> new ScheduleRange(LocalTime.of(8, 0), LocalTime.of(8, 0), false));
    }

    @Test
    void nextDayWithClosingAfterOpeningIsRejected() {
        assertThrows(InvalidInputException.class,
                () -> new ScheduleRange(LocalTime.of(8, 0), LocalTime.of(12, 0), true));
    }

    @Test
    void timesAreRequiredAndHaveMinutePrecision() {
        assertThrows(InvalidInputException.class, () -> new ScheduleRange(null, LocalTime.of(12, 0), false));
        assertThrows(InvalidInputException.class, () -> new ScheduleRange(LocalTime.of(8, 0), null, false));
        assertThrows(InvalidInputException.class,
                () -> new ScheduleRange(LocalTime.of(8, 0, 30), LocalTime.of(12, 0), false));
    }

    @Test
    void errorMessageShowsTheRealTimes() {
        InvalidInputException error = assertThrows(InvalidInputException.class,
                () -> new ScheduleRange(LocalTime.of(22, 0), LocalTime.of(4, 0), false));

        assertTrue(error.getMessage().contains("22:00-04:00"), error.getMessage());
    }

    @Test
    void touchingIntervalsDoNotOverlap() {
        assertFalse(ScheduleRange.overlap(480, 720, 720, 1200));
        assertTrue(ScheduleRange.overlap(480, 720, 719, 1200));
    }
}
