package com.edu.parking_api.spaces.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.spaces.application.dto.ChangeSpaceStatusCommand;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Cambia solo el estado administrativo; no borra y no calcula disponibilidad.
 * Se permite aunque la empresa o el estacionamiento estén inactivos, para poder cerrar plazas.
 */
@Service
public class ChangeSpaceStatusUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceLookup spaceLookup;
    private final ParkingSpaceRepository spaceRepository;

    public ChangeSpaceStatusUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingSpaceLookup spaceLookup,
            ParkingSpaceRepository spaceRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.spaceLookup = spaceLookup;
        this.spaceRepository = spaceRepository;
    }

    public ParkingSpace execute(UUID actorId, ChangeSpaceStatusCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, ParkingSpacePermissions.CHANGE_STATUS);
        companyLookup.requireExists(companyId);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);
        ParkingSpace space = spaceLookup.get(command.spaceId(), parking.getId());
        space.changeStatus(command.status());
        return spaceRepository.save(space);
    }
}
