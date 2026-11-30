package com.edu.parking_api.schedules.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.schedules.domain.model.SchedulePermissions;
import com.edu.parking_api.schedules.domain.model.WeeklySchedule;
import com.edu.parking_api.schedules.domain.repository.ParkingScheduleRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetWeeklyScheduleUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingScheduleRepository scheduleRepository;

    public GetWeeklyScheduleUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingScheduleRepository scheduleRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.scheduleRepository = scheduleRepository;
    }

    public WeeklySchedule execute(UUID actorId, UUID companyId, UUID parkingId) {
        permissionGuard.require(actorId, companyId, SchedulePermissions.VIEW);
        companyLookup.requireExists(companyId);

        Parking parking = parkingLookup.get(parkingId, companyId);
        return scheduleRepository.findByParkingId(parking.getId());
    }
}
