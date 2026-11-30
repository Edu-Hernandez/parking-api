package com.edu.parking_api.schedules.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.exception.CompanyNotActiveException;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.schedules.application.dto.DayInput;
import com.edu.parking_api.schedules.application.dto.OperatingCheck;
import com.edu.parking_api.schedules.application.dto.PutScheduleExceptionCommand;
import com.edu.parking_api.schedules.application.dto.RangeInput;
import com.edu.parking_api.schedules.application.dto.ReplaceWeeklyScheduleCommand;
import com.edu.parking_api.schedules.domain.exception.ScheduleExceptionNotFoundException;
import com.edu.parking_api.schedules.domain.model.DaySchedule;
import com.edu.parking_api.schedules.domain.model.NotOperatingReason;
import com.edu.parking_api.schedules.domain.model.ScheduleException;
import com.edu.parking_api.schedules.domain.model.SchedulePermissions;
import com.edu.parking_api.schedules.domain.model.ScheduleRange;
import com.edu.parking_api.schedules.domain.model.WeeklySchedule;
import com.edu.parking_api.schedules.domain.repository.ParkingScheduleRepository;
import com.edu.parking_api.schedules.domain.repository.ScheduleExceptionRepository;
import com.edu.parking_api.support.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScheduleUseCasesTest {

    private static final LocalDate THURSDAY = LocalDate.of(2026, 12, 24);

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID otherParkingId = UUID.randomUUID();

    private CompanyPermissionGuard guard;
    private CompanyRepository companyRepository;
    private ParkingRepository parkingRepository;
    private ParkingScheduleRepository scheduleRepository;
    private ScheduleExceptionRepository exceptionRepository;

    private GetWeeklyScheduleUseCase getWeekly;
    private ReplaceWeeklyScheduleUseCase replaceWeekly;
    private ListScheduleExceptionsUseCase listExceptions;
    private PutScheduleExceptionUseCase putException;
    private DeleteScheduleExceptionUseCase deleteException;
    private CheckOperatingUseCase checkOperating;

    @BeforeEach
    void setUp() {
        guard = mock(CompanyPermissionGuard.class);
        companyRepository = mock(CompanyRepository.class);
        parkingRepository = mock(ParkingRepository.class);
        scheduleRepository = mock(ParkingScheduleRepository.class);
        exceptionRepository = mock(ScheduleExceptionRepository.class);

        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        when(parkingRepository.findByIdAndCompanyId(parkingId, companyId))
                .thenReturn(Optional.of(Fixtures.parkingIn(parkingId, companyId, ParkingStatus.ACTIVE,
                        "America/Lima")));
        when(scheduleRepository.findByParkingId(parkingId)).thenReturn(WeeklySchedule.notConfigured());

        CompanyLookup companyLookup = new CompanyLookup(companyRepository);
        ParkingLookup parkingLookup = new ParkingLookup(parkingRepository);

        getWeekly = new GetWeeklyScheduleUseCase(guard, companyLookup, parkingLookup, scheduleRepository);
        replaceWeekly = new ReplaceWeeklyScheduleUseCase(guard, companyLookup, parkingLookup, scheduleRepository);
        listExceptions = new ListScheduleExceptionsUseCase(guard, companyLookup, parkingLookup, exceptionRepository);
        putException = new PutScheduleExceptionUseCase(guard, companyLookup, parkingLookup, exceptionRepository);
        deleteException = new DeleteScheduleExceptionUseCase(guard, companyLookup, parkingLookup, exceptionRepository);
        checkOperating = new CheckOperatingUseCase(
                guard, companyLookup, parkingLookup, scheduleRepository, exceptionRepository);
    }

    // ---- Permisos ----

    @Test
    void everyUseCaseRejectsActorWithoutPermissionBeforeTouchingRepositories() {
        doThrow(new PermissionDeniedException()).when(guard).require(eq(actorId), eq(companyId), anyString());
        Instant from = Instant.parse("2026-12-24T14:00:00Z");

        assertThrows(PermissionDeniedException.class, () -> getWeekly.execute(actorId, companyId, parkingId));
        assertThrows(PermissionDeniedException.class, () -> replaceWeekly.execute(actorId, replaceCommand()));
        assertThrows(PermissionDeniedException.class,
                () -> listExceptions.execute(actorId, companyId, parkingId, null, null));
        assertThrows(PermissionDeniedException.class, () -> putException.execute(actorId, closedException()));
        assertThrows(PermissionDeniedException.class,
                () -> deleteException.execute(actorId, companyId, parkingId, THURSDAY));
        assertThrows(PermissionDeniedException.class, () -> checkOperating.execute(
                actorId, companyId, parkingId, from, from.plusSeconds(3600)));

        verifyNoInteractions(companyRepository, parkingRepository, scheduleRepository, exceptionRepository);
    }

    @Test
    void readsNeedViewAndWritesNeedUpdate() {
        Instant from = Instant.parse("2026-12-24T14:00:00Z");
        when(exceptionRepository.deleteByParkingIdAndDate(parkingId, THURSDAY)).thenReturn(true);

        getWeekly.execute(actorId, companyId, parkingId);
        listExceptions.execute(actorId, companyId, parkingId, null, null);
        checkOperating.execute(actorId, companyId, parkingId, from, from.plusSeconds(3600));
        verify(guard, times(3)).require(actorId, companyId, SchedulePermissions.VIEW);

        replaceWeekly.execute(actorId, replaceCommand());
        putException.execute(actorId, closedException());
        deleteException.execute(actorId, companyId, parkingId, THURSDAY);
        verify(guard, times(3)).require(actorId, companyId, SchedulePermissions.UPDATE);
    }

    // ---- Horario semanal ----

    @Test
    void replaceBuildsTheWeekAndSavesItWholeWithoutTouchingOtherParkings() {
        WeeklySchedule saved = replaceWeekly.execute(actorId, new ReplaceWeeklyScheduleCommand(
                companyId, parkingId, List.of(
                new DayInput(1, false, List.of(range(8, 12), range(14, 20))),
                new DayInput(5, false, List.of(new RangeInput(LocalTime.of(22, 0), LocalTime.of(4, 0), true))),
                new DayInput(7, true, List.of()))));

        assertEquals(2, saved.rangesFor(DayOfWeek.MONDAY).size());
        assertTrue(saved.rangesFor(DayOfWeek.FRIDAY).get(0).closesNextDay());
        assertTrue(saved.rangesFor(DayOfWeek.SUNDAY).isEmpty());
        assertTrue(saved.rangesFor(DayOfWeek.TUESDAY).isEmpty());
        verify(scheduleRepository).replace(parkingId, saved);
    }

    @Test
    void replaceWithInvalidWeekDoesNotTouchWhatIsStored() {
        // Lunes con tramos solapados.
        ReplaceWeeklyScheduleCommand overlapping = new ReplaceWeeklyScheduleCommand(companyId, parkingId,
                List.of(new DayInput(1, false, List.of(range(8, 13), range(12, 20)))));
        assertThrows(InvalidInputException.class, () -> replaceWeekly.execute(actorId, overlapping));

        // Día fuera de 1 a 7, día repetido y semana vacía.
        assertThrows(InvalidInputException.class, () -> replaceWeekly.execute(actorId,
                new ReplaceWeeklyScheduleCommand(companyId, parkingId, List.of(new DayInput(0, true, List.of())))));
        assertThrows(InvalidInputException.class, () -> replaceWeekly.execute(actorId,
                new ReplaceWeeklyScheduleCommand(companyId, parkingId, List.of(
                        new DayInput(1, true, List.of()), new DayInput(1, true, List.of())))));
        assertThrows(InvalidInputException.class, () -> replaceWeekly.execute(actorId,
                new ReplaceWeeklyScheduleCommand(companyId, parkingId, List.of())));

        verify(scheduleRepository, never()).replace(any(), any());
    }

    @Test
    void replaceRequiresActiveCompanyAndAParkingOfThatCompany() {
        UUID inactiveCompany = UUID.randomUUID();
        when(companyRepository.findById(inactiveCompany))
                .thenReturn(Optional.of(Fixtures.company(inactiveCompany, "Cerrada", CompanyStatus.INACTIVE)));
        assertThrows(CompanyNotActiveException.class, () -> replaceWeekly.execute(actorId,
                new ReplaceWeeklyScheduleCommand(inactiveCompany, parkingId, replaceCommand().days())));

        assertThrows(ParkingNotFoundException.class, () -> replaceWeekly.execute(actorId,
                new ReplaceWeeklyScheduleCommand(companyId, otherParkingId, replaceCommand().days())));

        verify(scheduleRepository, never()).replace(any(), any());
    }

    @Test
    void getReturnsTheStoredWeekOrNotConfigured() {
        assertFalse(getWeekly.execute(actorId, companyId, parkingId).isConfigured());

        WeeklySchedule stored = WeeklySchedule.of(List.of(DaySchedule.closedDay(DayOfWeek.SUNDAY)));
        when(scheduleRepository.findByParkingId(parkingId)).thenReturn(stored);
        assertSame(stored, getWeekly.execute(actorId, companyId, parkingId));

        assertThrows(ParkingNotFoundException.class,
                () -> getWeekly.execute(actorId, companyId, otherParkingId));
    }

    // ---- Excepciones ----

    @Test
    void putSavesTheExceptionForTheDate() {
        ScheduleException saved = putException.execute(actorId, new PutScheduleExceptionCommand(
                companyId, parkingId, THURSDAY, false, " Horario especial ", List.of(range(8, 14))));

        assertEquals("Horario especial", saved.reason());
        assertEquals(1, saved.ranges().size());
        verify(exceptionRepository).replace(parkingId, saved);
    }

    @Test
    void putRejectsInvalidExceptionsWithoutSaving() {
        assertThrows(InvalidInputException.class, () -> putException.execute(actorId,
                new PutScheduleExceptionCommand(companyId, parkingId, THURSDAY, false, null, List.of())));
        assertThrows(InvalidInputException.class, () -> putException.execute(actorId,
                new PutScheduleExceptionCommand(companyId, parkingId, THURSDAY, true, null, List.of(range(8, 9)))));

        verify(exceptionRepository, never()).replace(any(), any());
    }

    @Test
    void deleteRemovesTheExceptionOrReportsItDoesNotExist() {
        when(exceptionRepository.deleteByParkingIdAndDate(parkingId, THURSDAY)).thenReturn(true);
        assertDoesNotThrow(() -> deleteException.execute(actorId, companyId, parkingId, THURSDAY));

        LocalDate other = THURSDAY.plusDays(1);
        when(exceptionRepository.deleteByParkingIdAndDate(parkingId, other)).thenReturn(false);
        assertThrows(ScheduleExceptionNotFoundException.class,
                () -> deleteException.execute(actorId, companyId, parkingId, other));
    }

    @Test
    void listFiltersByDateRangeAndRejectsReversedRange() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);

        listExceptions.execute(actorId, companyId, parkingId, from, to);
        verify(exceptionRepository).findByParkingId(parkingId, from, to);

        assertThrows(InvalidInputException.class,
                () -> listExceptions.execute(actorId, companyId, parkingId, to, from));
    }

    // ---- ¿Opera en el intervalo? ----

    @Test
    void checkUsesTheParkingTimeZone() {
        UUID madridParking = UUID.randomUUID();
        when(parkingRepository.findByIdAndCompanyId(madridParking, companyId)).thenReturn(Optional.of(
                Fixtures.parkingIn(madridParking, companyId, ParkingStatus.ACTIVE, "Europe/Madrid")));
        WeeklySchedule weekly = WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.THURSDAY, List.of(new ScheduleRange(
                        LocalTime.of(8, 0), LocalTime.of(12, 0), false)))));
        when(scheduleRepository.findByParkingId(parkingId)).thenReturn(weekly);
        when(scheduleRepository.findByParkingId(madridParking)).thenReturn(weekly);

        // 13:00Z-15:00Z: 08:00-10:00 en Lima, 14:00-16:00 en Madrid.
        Instant from = Instant.parse("2026-12-24T13:00:00Z");
        Instant to = Instant.parse("2026-12-24T15:00:00Z");

        OperatingCheck lima = checkOperating.execute(actorId, companyId, parkingId, from, to);
        assertTrue(lima.operating());
        assertEquals("America/Lima", lima.timezone());
        assertNull(lima.reason());

        OperatingCheck madrid = checkOperating.execute(actorId, companyId, madridParking, from, to);
        assertFalse(madrid.operating());
        assertEquals(NotOperatingReason.OUTSIDE_HOURS, madrid.reason());
        assertEquals("Europe/Madrid", madrid.timezone());
    }

    @Test
    void checkLoadsExceptionsFromTheDayBeforeToTheLastDay() {
        when(scheduleRepository.findByParkingId(parkingId)).thenReturn(WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.THURSDAY, List.of(new ScheduleRange(
                        LocalTime.of(8, 0), LocalTime.of(20, 0), false))))));
        // 2026-12-24T14:00Z = 09:00 en Lima; 2026-12-25T14:00Z = 09:00 del día siguiente.
        Instant from = Instant.parse("2026-12-24T14:00:00Z");
        Instant to = Instant.parse("2026-12-25T14:00:00Z");

        checkOperating.execute(actorId, companyId, parkingId, from, to);

        verify(exceptionRepository).findByParkingId(parkingId, LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 25));
    }

    @Test
    void checkAppliesExceptionsLoadedForTheRange() {
        when(scheduleRepository.findByParkingId(parkingId)).thenReturn(WeeklySchedule.of(List.of(
                DaySchedule.open(DayOfWeek.THURSDAY, List.of(new ScheduleRange(
                        LocalTime.of(8, 0), LocalTime.of(20, 0), false))))));
        when(exceptionRepository.findByParkingId(eq(parkingId), any(), any())).thenReturn(List.of(
                new ScheduleException(THURSDAY, "Nochebuena", true, List.of())));

        OperatingCheck result = checkOperating.execute(actorId, companyId, parkingId,
                Instant.parse("2026-12-24T15:00:00Z"), Instant.parse("2026-12-24T17:00:00Z"));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.CLOSED_BY_EXCEPTION, result.reason());
    }

    @Test
    void checkWithoutScheduleDoesNotLookForExceptions() {
        OperatingCheck result = checkOperating.execute(actorId, companyId, parkingId,
                Instant.parse("2026-12-24T15:00:00Z"), Instant.parse("2026-12-24T17:00:00Z"));

        assertEquals(NotOperatingReason.SCHEDULE_NOT_CONFIGURED, result.reason());
        verifyNoInteractions(exceptionRepository);
    }

    @Test
    void checkReportsAnInactiveParking() {
        UUID inactiveParking = UUID.randomUUID();
        when(parkingRepository.findByIdAndCompanyId(inactiveParking, companyId)).thenReturn(Optional.of(
                Fixtures.parkingIn(inactiveParking, companyId, ParkingStatus.INACTIVE, "America/Lima")));
        when(scheduleRepository.findByParkingId(inactiveParking)).thenReturn(
                WeeklySchedule.of(List.of(DaySchedule.closedDay(DayOfWeek.SUNDAY))));

        OperatingCheck result = checkOperating.execute(actorId, companyId, inactiveParking,
                Instant.parse("2026-12-24T15:00:00Z"), Instant.parse("2026-12-24T17:00:00Z"));

        assertEquals(NotOperatingReason.PARKING_INACTIVE, result.reason());
    }

    @Test
    void checkRejectsInvalidIntervals() {
        Instant from = Instant.parse("2026-12-24T14:00:00Z");

        assertThrows(InvalidInputException.class,
                () -> checkOperating.execute(actorId, companyId, parkingId, from, from));
        assertThrows(InvalidInputException.class,
                () -> checkOperating.execute(actorId, companyId, parkingId, from, from.minusSeconds(60)));
        assertThrows(InvalidInputException.class, () -> checkOperating.execute(
                actorId, companyId, parkingId, from, from.plus(CheckOperatingUseCase.MAX_INTERVAL).plusSeconds(1)));
        assertDoesNotThrow(() -> checkOperating.execute(
                actorId, companyId, parkingId, from, from.plus(CheckOperatingUseCase.MAX_INTERVAL)));
    }

    @Test
    void checkOfAParkingOfAnotherCompanyIsNotFound() {
        Instant from = Instant.parse("2026-12-24T14:00:00Z");

        assertThrows(ParkingNotFoundException.class, () -> checkOperating.execute(
                actorId, companyId, otherParkingId, from, from.plusSeconds(3600)));
    }

    // ---- Ayudas ----

    private ReplaceWeeklyScheduleCommand replaceCommand() {
        return new ReplaceWeeklyScheduleCommand(companyId, parkingId,
                List.of(new DayInput(1, false, List.of(range(8, 12)))));
    }

    private PutScheduleExceptionCommand closedException() {
        return new PutScheduleExceptionCommand(companyId, parkingId, THURSDAY, true, "Feriado", List.of());
    }

    private static RangeInput range(int openHour, int closeHour) {
        return new RangeInput(LocalTime.of(openHour, 0), LocalTime.of(closeHour, 0), false);
    }
}
