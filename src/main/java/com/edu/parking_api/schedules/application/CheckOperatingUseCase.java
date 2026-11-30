package com.edu.parking_api.schedules.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.schedules.application.dto.OperatingCheck;
import com.edu.parking_api.schedules.domain.model.OperatingHours;
import com.edu.parking_api.schedules.domain.model.OperatingResult;
import com.edu.parking_api.schedules.domain.model.ScheduleException;
import com.edu.parking_api.schedules.domain.model.SchedulePermissions;
import com.edu.parking_api.schedules.domain.model.WeeklySchedule;
import com.edu.parking_api.schedules.domain.repository.ParkingScheduleRepository;
import com.edu.parking_api.schedules.domain.repository.ScheduleExceptionRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Responde si un estacionamiento opera de forma continua en un intervalo, según su zona horaria,
 * su horario semanal y las excepciones por fecha. El estado administrativo de las plazas no
 * interviene: la disponibilidad por reservas se calcula aparte.
 */
@Service
public class CheckOperatingUseCase {

    public static final Duration MAX_INTERVAL = Duration.ofDays(31);

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingScheduleRepository scheduleRepository;
    private final ScheduleExceptionRepository exceptionRepository;

    public CheckOperatingUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingScheduleRepository scheduleRepository,
            ScheduleExceptionRepository exceptionRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.scheduleRepository = scheduleRepository;
        this.exceptionRepository = exceptionRepository;
    }

    public OperatingCheck execute(UUID actorId, UUID companyId, UUID parkingId, Instant from, Instant to) {
        permissionGuard.require(actorId, companyId, SchedulePermissions.VIEW);
        companyLookup.requireExists(companyId);

        Parking parking = parkingLookup.get(parkingId, companyId);
        return check(parking, from, to);
    }

    /**
     * Misma consulta, para quien ya autorizó y cargó el estacionamiento (por ejemplo, el futuro módulo de reservas).
     */
    public OperatingCheck check(Parking parking, Instant from, Instant to) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new InvalidInputException("El inicio del intervalo debe ser anterior a su fin");
        }
        if (Duration.between(from, to).compareTo(MAX_INTERVAL) > 0) {
            throw new InvalidInputException("El intervalo no puede superar los 31 días");
        }

        ZoneId zone = ZoneId.of(parking.getTimezone());
        WeeklySchedule weekly = scheduleRepository.findByParkingId(parking.getId());
        Map<LocalDate, ScheduleException> exceptions = new HashMap<>();
        if (weekly.isConfigured()) {
            exceptionRepository.findByParkingId(
                            parking.getId(),
                            OperatingHours.firstRelevantDate(zone, from),
                            OperatingHours.lastRelevantDate(zone, to))
                    .forEach(exception -> exceptions.put(exception.date(), exception));
        }

        OperatingResult result = OperatingHours.check(
                zone, parking.getStatus() == ParkingStatus.ACTIVE, weekly, exceptions, from, to);
        return new OperatingCheck(result.operating(), result.reason(), zone.getId());
    }
}
