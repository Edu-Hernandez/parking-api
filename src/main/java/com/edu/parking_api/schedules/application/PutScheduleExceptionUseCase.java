package com.edu.parking_api.schedules.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.schedules.application.dto.PutScheduleExceptionCommand;
import com.edu.parking_api.schedules.application.dto.RangeInput;
import com.edu.parking_api.schedules.domain.model.ScheduleException;
import com.edu.parking_api.schedules.domain.model.SchedulePermissions;
import com.edu.parking_api.schedules.domain.repository.ScheduleExceptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Crea la excepción de una fecha o reemplaza la que ya había. Es idempotente:
 * repetir la misma llamada deja el mismo resultado.
 */
@Service
public class PutScheduleExceptionUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ScheduleExceptionRepository exceptionRepository;

    public PutScheduleExceptionUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ScheduleExceptionRepository exceptionRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.exceptionRepository = exceptionRepository;
    }

    @Transactional
    public ScheduleException execute(UUID actorId, PutScheduleExceptionCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, SchedulePermissions.UPDATE);
        companyLookup.requireActive(companyId);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);

        ScheduleException exception = new ScheduleException(
                command.date(),
                command.reason(),
                command.closed(),
                RangeInput.toDomain(command.ranges())
        );
        exceptionRepository.replace(parking.getId(), exception);
        return exception;
    }
}
