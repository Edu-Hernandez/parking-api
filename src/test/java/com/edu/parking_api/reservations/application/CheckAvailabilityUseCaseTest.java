package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.reservations.application.dto.AvailabilityResult;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import com.edu.parking_api.schedules.application.CheckOperatingUseCase;
import com.edu.parking_api.schedules.domain.model.DaySchedule;
import com.edu.parking_api.schedules.domain.model.NotOperatingReason;
import com.edu.parking_api.schedules.domain.model.ScheduleRange;
import com.edu.parking_api.schedules.domain.model.WeeklySchedule;
import com.edu.parking_api.schedules.domain.repository.ParkingScheduleRepository;
import com.edu.parking_api.schedules.domain.repository.ScheduleExceptionRepository;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import com.edu.parking_api.support.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 2026-06-01 es lunes. Lima es UTC-5 todo el año; por eso 14:00Z son las 09:00 en Lima.
 */
class CheckAvailabilityUseCaseTest {

    private static final String LIMA = "America/Lima";
    private static final String MADRID = "Europe/Madrid";

    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID spaceA1 = UUID.randomUUID();
    private final UUID spaceA2 = UUID.randomUUID();
    private final UUID spaceA3 = UUID.randomUUID();

    private CompanyRepository companyRepository;
    private ParkingRepository parkingRepository;
    private ParkingScheduleRepository scheduleRepository;
    private ParkingSpaceRepository spaceRepository;
    private SpaceOccupancy spaceOccupancy;

    private CheckAvailabilityUseCase checkAvailability;

    @BeforeEach
    void setUp() {
        companyRepository = mock(CompanyRepository.class);
        parkingRepository = mock(ParkingRepository.class);
        scheduleRepository = mock(ParkingScheduleRepository.class);
        spaceRepository = mock(ParkingSpaceRepository.class);
        spaceOccupancy = mock(SpaceOccupancy.class);
        ScheduleExceptionRepository exceptionRepository = mock(ScheduleExceptionRepository.class);
        when(exceptionRepository.findByParkingId(eq(parkingId), any(), any())).thenReturn(List.of());

        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        givenParking(LIMA, ParkingStatus.ACTIVE);
        givenSchedule(mondayFromEightToSix());
        when(spaceRepository.findAllByParkingId(eq(parkingId), eq(SpaceStatus.AVAILABLE), any()))
                .thenReturn(List.of(space(spaceA1, "A1"), space(spaceA2, "A2"), space(spaceA3, "A3")));
        when(spaceOccupancy.findOccupiedSpaceIds(eq(parkingId), any(), any())).thenReturn(Set.of());

        ParkingLookup parkingLookup = new ParkingLookup(parkingRepository);
        CompanyLookup companyLookup = new CompanyLookup(companyRepository);
        CheckOperatingUseCase checkOperating = new CheckOperatingUseCase(
                mock(CompanyPermissionGuard.class), companyLookup, parkingLookup, scheduleRepository, exceptionRepository);
        checkAvailability = new CheckAvailabilityUseCase(
                parkingLookup, companyLookup, checkOperating, spaceRepository, spaceOccupancy);
    }

    // ---- Qué plazas se ofrecen ----

    @Test
    void offersEnabledSpacesWithoutBlockingReservationsInTheInterval() {
        when(spaceOccupancy.findOccupiedSpaceIds(eq(parkingId), any(), any())).thenReturn(Set.of(spaceA2));

        AvailabilityResult result = checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(11));

        assertTrue(result.operating());
        assertNull(result.reason());
        assertEquals(List.of("A1", "A3"), result.spaces().stream().map(space -> space.getCode()).toList());
    }

    @Test
    void aSpaceReservedInTheSameIntervalIsNeverOffered() {
        when(spaceOccupancy.findOccupiedSpaceIds(parkingId, mondayLima(9), mondayLima(11))).thenReturn(Set.of(spaceA1));

        AvailabilityResult result = checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(11));

        assertFalse(result.spaces().stream().anyMatch(space -> space.getId().equals(spaceA1)));
    }

    @Test
    void onlyAdministrativelyEnabledSpacesAreRequestedFromTheRepository() {
        checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(11));

        // Plazas en MAINTENANCE o INACTIVE nunca llegan a ofrecerse.
        verify(spaceRepository).findAllByParkingId(parkingId, SpaceStatus.AVAILABLE, null);
    }

    @Test
    void spaceTypeFilterIsPassedToTheRepository() {
        checkAvailability.execute(parkingId, SpaceType.MOTORCYCLE, mondayLima(9), mondayLima(11));

        verify(spaceRepository).findAllByParkingId(parkingId, SpaceStatus.AVAILABLE, SpaceType.MOTORCYCLE);
    }

    @Test
    void occupancyIsQueriedForTheExactRequestedInterval() {
        checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(11));

        verify(spaceOccupancy).findOccupiedSpaceIds(parkingId, mondayLima(9), mondayLima(11));
    }

    // ---- Horario y zona horaria ----

    @Test
    void closedDayReturnsNoSpacesWithTheReasonAndSkipsTheOccupancyQuery() {
        // Martes 2026-06-02 no tiene horario.
        AvailabilityResult result = checkAvailability.execute(parkingId, null, mondayLima(33), mondayLima(35));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.CLOSED_DAY, result.reason());
        assertTrue(result.spaces().isEmpty());
        verify(spaceOccupancy, never()).findOccupiedSpaceIds(any(), any(), any());
    }

    @Test
    void intervalOutsideOpeningHoursIsNotAvailable() {
        AvailabilityResult result = checkAvailability.execute(parkingId, null, mondayLima(17), mondayLima(19));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.OUTSIDE_HOURS, result.reason());
        assertTrue(result.spaces().isEmpty());
    }

    @Test
    void contiguousToTheClosingTimeIsAvailable() {
        // Lunes 08:00-18:00: terminar exactamente a las 18:00 cabe.
        AvailabilityResult result = checkAvailability.execute(parkingId, null, mondayLima(16), mondayLima(18));

        assertTrue(result.operating());
        assertEquals(3, result.spaces().size());
    }

    @Test
    void scheduleIsEvaluatedInTheParkingTimeZoneNotInUtc() {
        // 2026-06-02T01:00Z a 03:00Z es martes en UTC (sin horario), pero lunes 20:00-22:00 en Lima:
        // lunes sí tiene horario, así que la razón es OUTSIDE_HOURS y no CLOSED_DAY.
        AvailabilityResult result = checkAvailability.execute(
                parkingId, null, Instant.parse("2026-06-02T01:00:00Z"), Instant.parse("2026-06-02T03:00:00Z"));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.OUTSIDE_HOURS, result.reason());
        assertEquals(LIMA, result.timezone());
    }

    @Test
    void nightScheduleCoversAnIntervalThatCrossesMidnight() {
        // Viernes 22:00 -> sábado 04:00 en Lima. Viernes 23:00 a sábado 03:00 en Lima = 04:00Z a 08:00Z del sábado.
        givenSchedule(DaySchedule.open(DayOfWeek.FRIDAY, List.of(new ScheduleRange(LocalTime.of(22, 0), LocalTime.of(4, 0), true))));
        Instant from = Instant.parse("2026-06-06T04:00:00Z");
        Instant to = Instant.parse("2026-06-06T08:00:00Z");

        AvailabilityResult result = checkAvailability.execute(parkingId, null, from, to);

        assertTrue(result.operating());
        assertEquals(3, result.spaces().size());
        verify(spaceOccupancy).findOccupiedSpaceIds(parkingId, from, to);
    }

    @Test
    void nightScheduleDoesNotCoverTheMorningAfterItCloses() {
        givenSchedule(DaySchedule.open(DayOfWeek.FRIDAY, List.of(new ScheduleRange(LocalTime.of(22, 0), LocalTime.of(4, 0), true))));
        // Hasta las 05:00 en Lima del sábado: pasa del cierre de las 04:00.
        AvailabilityResult result = checkAvailability.execute(
                parkingId, null, Instant.parse("2026-06-06T04:00:00Z"), Instant.parse("2026-06-06T10:00:00Z"));

        assertFalse(result.operating());
    }

    @Test
    void sameInstantsGiveDifferentAnswersInDifferentTimeZones() {
        // 15:00Z a 17:00Z: en Lima (UTC-5) son las 10:00-12:00 del lunes, dentro del horario 08:00-18:00;
        // en Madrid (UTC+2 en verano) son las 17:00-19:00, y pasa del cierre de las 18:00.
        Instant from = Instant.parse("2026-06-01T15:00:00Z");
        Instant to = Instant.parse("2026-06-01T17:00:00Z");

        assertTrue(checkAvailability.execute(parkingId, null, from, to).operating());

        givenParking(MADRID, ParkingStatus.ACTIVE);
        AvailabilityResult madrid = checkAvailability.execute(parkingId, null, from, to);
        assertFalse(madrid.operating());
        assertEquals(NotOperatingReason.OUTSIDE_HOURS, madrid.reason());
        assertEquals(MADRID, madrid.timezone());
    }

    @Test
    void inactiveParkingIsNotAvailable() {
        givenParking(LIMA, ParkingStatus.INACTIVE);

        AvailabilityResult result = checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(11));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.PARKING_INACTIVE, result.reason());
        assertTrue(result.spaces().isEmpty());
    }

    @Test
    void parkingWithoutScheduleIsNotAvailable() {
        when(scheduleRepository.findByParkingId(parkingId)).thenReturn(WeeklySchedule.notConfigured());

        AvailabilityResult result = checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(11));

        assertFalse(result.operating());
        assertEquals(NotOperatingReason.SCHEDULE_NOT_CONFIGURED, result.reason());
    }

    // ---- Existencia y entrada ----

    @Test
    void unknownParkingIsNotFound() {
        assertThrows(ParkingNotFoundException.class,
                () -> checkAvailability.execute(UUID.randomUUID(), null, mondayLima(9), mondayLima(11)));
    }

    @Test
    void parkingOfAnInactiveCompanyIsNotOffered() {
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.SUSPENDED)));

        assertThrows(ParkingNotFoundException.class,
                () -> checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(11)));
    }

    @Test
    void invalidIntervalsAreRejected() {
        assertThrows(InvalidInputException.class,
                () -> checkAvailability.execute(parkingId, null, mondayLima(11), mondayLima(9)));
        assertThrows(InvalidInputException.class,
                () -> checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(9)));
        assertThrows(InvalidInputException.class,
                () -> checkAvailability.execute(parkingId, null, mondayLima(9), mondayLima(9 + 24 * 32)));
    }

    // ---- Apoyo ----

    private void givenParking(String timezone, ParkingStatus status) {
        when(parkingRepository.findById(parkingId))
                .thenReturn(Optional.of(Fixtures.parkingIn(parkingId, companyId, status, timezone)));
    }

    private void givenSchedule(DaySchedule... days) {
        when(scheduleRepository.findByParkingId(parkingId)).thenReturn(WeeklySchedule.of(List.of(days)));
    }

    /** Horario base de las pruebas: solo el lunes, de 08:00 a 18:00. */
    private static DaySchedule mondayFromEightToSix() {
        return DaySchedule.open(DayOfWeek.MONDAY,
                List.of(new ScheduleRange(LocalTime.of(8, 0), LocalTime.of(18, 0), false)));
    }

    /** Hora local de Lima del lunes 2026-06-01 más {@code hours} horas (puede pasar de 24). */
    private static Instant mondayLima(int hours) {
        return Instant.parse("2026-06-01T05:00:00Z").plusSeconds(hours * 3600L);
    }

    private static ParkingSpace space(UUID id, String code) {
        return Fixtures.space(id, UUID.randomUUID(), code, SpaceStatus.AVAILABLE);
    }
}
