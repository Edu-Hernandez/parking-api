package com.edu.parking_api.parkings.application;

import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.domain.exception.ParkingLayoutNotFoundException;
import com.edu.parking_api.parkings.domain.model.ParkingLayout;
import com.edu.parking_api.parkings.domain.model.ParkingPermissions;
import com.edu.parking_api.parkings.domain.repository.ParkingLayoutRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetParkingLayoutUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final ParkingLookup parkingLookup;
    private final ParkingLayoutRepository layoutRepository;

    public GetParkingLayoutUseCase(
            CompanyPermissionGuard permissionGuard,
            ParkingLookup parkingLookup,
            ParkingLayoutRepository layoutRepository) {
        this.permissionGuard = permissionGuard;
        this.parkingLookup = parkingLookup;
        this.layoutRepository = layoutRepository;
    }

    public ParkingLayout execute(UUID actorId, UUID companyId, UUID parkingId) {
        permissionGuard.require(actorId, companyId, ParkingPermissions.VIEW);
        parkingLookup.get(parkingId, companyId);

        return layoutRepository.findByParkingId(parkingId)
                .orElseThrow(ParkingLayoutNotFoundException::new);
    }
}
