package com.edu.parking_api.spaces.application;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.common.Paging;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ListSpacesUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceRepository spaceRepository;

    public ListSpacesUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingSpaceRepository spaceRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.spaceRepository = spaceRepository;
    }

    // status y spaceType null no filtran. Page y size fuera de rango se ajustan en vez de fallar.
    // El status es el administrativo; la disponibilidad por reservas no se calcula aquí.
    public PageResult<ParkingSpace> execute(
            UUID actorId, UUID companyId, UUID parkingId,
            SpaceStatus status, SpaceType spaceType, int page, int size) {
        permissionGuard.require(actorId, companyId, ParkingSpacePermissions.VIEW);
        companyLookup.requireExists(companyId);

        Parking parking = parkingLookup.get(parkingId, companyId);
        return spaceRepository.findByParkingId(
                parking.getId(), status, spaceType, Paging.page(page), Paging.size(size));
    }
}
