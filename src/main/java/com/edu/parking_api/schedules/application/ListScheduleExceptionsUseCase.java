package com.edu.parking_api.schedules.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.schedules.domain.model.ScheduleException;
import com.edu.parking_api.schedules.domain.model.SchedulePermissions;
import com.edu.parking_api.schedules.domain.repository.ScheduleExceptionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ListScheduleExceptionsUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ScheduleExceptionRepository exceptionRepository;

    public ListScheduleExceptionsUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ScheduleExceptionRepository exceptionRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.exceptionRepository = exceptionRepository;
    }

    // from y to null no acotan; los extremos son inclusivos. Orden: por fecha.
    public List<ScheduleException> execute(
            UUID actorId, UUID companyId, UUID parkingId, LocalDate from, LocalDate to) {
        permissionGuard.require(actorId, companyId, SchedulePermissions.VIEW);
        companyLookup.requireExists(companyId);

        Parking parking = parkingLookup.get(parkingId, companyId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidInputException("La fecha inicial no puede ser posterior a la final");
        }
        return exceptionRepository.findByParkingId(parking.getId(), from, to);
    }
}
