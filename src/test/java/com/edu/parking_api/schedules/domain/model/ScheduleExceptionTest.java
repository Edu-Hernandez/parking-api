package com.edu.parking_api.schedules.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleExceptionTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 24);

    @Test
    void closedExceptionNormalizesTheReason() {
        ScheduleException exception = new ScheduleException(DATE, "  Feriado  ", true, List.of());

        assertEquals("Feriado", exception.reason());
        assertTrue(exception.closed());
        assertNull(new ScheduleException(DATE, "   ", true, null).reason());
    }

    @Test
    void closedExceptionCannotHaveRangesAndOpenOneNeedsThem() {
        assertThrows(InvalidInputException.class,
                () -> new ScheduleException(DATE, null, true, List.of(range(8, 12))));
        assertThrows(InvalidInputException.class,
                () -> new ScheduleException(DATE, null, false, List.of()));
    }

    @Test
    void rangesOfTheSameDateCannotOverlapButMayTouch() {
        assertThrows(InvalidInputException.class,
                () -> new ScheduleException(DATE, null, false, List.of(range(8, 13), range(12, 14))));
        assertDoesNotThrow(
                () -> new ScheduleException(DATE, null, false, List.of(range(8, 12), range(12, 14))));
    }

    @Test
    void dateIsRequiredAndReasonIsLimited() {
        assertThrows(InvalidInputException.class, () -> new ScheduleException(null, null, true, List.of()));
        assertThrows(InvalidInputException.class,
                () -> new ScheduleException(DATE, "x".repeat(256), true, List.of()));
    }

    private static ScheduleRange range(int openHour, int closeHour) {
        return new ScheduleRange(LocalTime.of(openHour, 0), LocalTime.of(closeHour, 0), false);
    }
}
