package com.edu.parking_api.schedules.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.schedules.domain.exception.ScheduleExceptionNotFoundException;
import com.edu.parking_api.schedules.domain.model.SchedulePermissions;
import com.edu.parking_api.schedules.domain.repository.ScheduleExceptionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Elimina la excepción de una fecha, y ese día vuelve a regirse por el horario semanal.
 * Es configuración, no historial, así que se borra de verdad.
 */
@Service
public class DeleteScheduleExceptionUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ScheduleExceptionRepository exceptionRepository;

    public DeleteScheduleExceptionUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ScheduleExceptionRepository exceptionRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.exceptionRepository = exceptionRepository;
    }

    public void execute(UUID actorId, UUID companyId, UUID parkingId, LocalDate date) {
        permissionGuard.require(actorId, companyId, SchedulePermissions.UPDATE);
        companyLookup.requireActive(companyId);

        Parking parking = parkingLookup.get(parkingId, companyId);
        if (!exceptionRepository.deleteByParkingIdAndDate(parking.getId(), date)) {
            throw new ScheduleExceptionNotFoundException();
        }
    }
}
