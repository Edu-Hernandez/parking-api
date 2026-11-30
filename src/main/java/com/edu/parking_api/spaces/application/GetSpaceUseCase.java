package com.edu.parking_api.spaces.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetSpaceUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceLookup spaceLookup;

    public GetSpaceUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingSpaceLookup spaceLookup) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.spaceLookup = spaceLookup;
    }

    public ParkingSpace execute(UUID actorId, UUID companyId, UUID parkingId, UUID spaceId) {
        permissionGuard.require(actorId, companyId, ParkingSpacePermissions.VIEW);
        companyLookup.requireExists(companyId);

        Parking parking = parkingLookup.get(parkingId, companyId);
        return spaceLookup.get(spaceId, parking.getId());
    }
}
