package com.edu.parking_api.schedules.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.schedules.application.dto.DayInput;
import com.edu.parking_api.schedules.application.dto.RangeInput;
import com.edu.parking_api.schedules.application.dto.ReplaceWeeklyScheduleCommand;
import com.edu.parking_api.schedules.domain.model.DaySchedule;
import com.edu.parking_api.schedules.domain.model.SchedulePermissions;
import com.edu.parking_api.schedules.domain.model.WeeklySchedule;
import com.edu.parking_api.schedules.domain.repository.ParkingScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Reemplaza el horario semanal completo. Los días que no se envían quedan cerrados.
 * Se valida la semana entera antes de tocar lo guardado.
 */
@Service
public class ReplaceWeeklyScheduleUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingScheduleRepository scheduleRepository;

    public ReplaceWeeklyScheduleUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingScheduleRepository scheduleRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.scheduleRepository = scheduleRepository;
    }

    @Transactional
    public WeeklySchedule execute(UUID actorId, ReplaceWeeklyScheduleCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, SchedulePermissions.UPDATE);
        companyLookup.requireActive(companyId);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);

        List<DaySchedule> days = command.days() == null ? List.of() : command.days().stream()
                .map(this::toDomain)
                .toList();
        WeeklySchedule schedule = WeeklySchedule.of(days);

        scheduleRepository.replace(parking.getId(), schedule);
        return schedule;
    }

    private DaySchedule toDomain(DayInput input) {
        return new DaySchedule(
                DaySchedule.toDayOfWeek(input.dayOfWeek()),
                input.closed(),
                RangeInput.toDomain(input.ranges())
        );
    }
}
