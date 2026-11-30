package com.edu.parking_api.spaces.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.spaces.application.dto.UpdateSpaceCommand;
import com.edu.parking_api.spaces.domain.exception.DuplicateSpaceCodeException;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Edita los datos del espacio. El estado administrativo no se toca aquí:
 * tiene su propio caso de uso y su propio permiso.
 */
@Service
public class UpdateSpaceUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceLookup spaceLookup;
    private final ParkingSpaceRepository spaceRepository;

    public UpdateSpaceUseCase(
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

    public ParkingSpace execute(UUID actorId, UpdateSpaceCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, ParkingSpacePermissions.UPDATE);
        companyLookup.requireActive(companyId);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);
        ParkingSpace space = spaceLookup.get(command.spaceId(), parking.getId());

        // La unicidad excluye al propio espacio: re-enviar su código actual no es un duplicado.
        String code = ParkingSpace.normalizeCode(command.code());
        if (spaceRepository.existsByParkingIdAndCodeAndIdNot(parking.getId(), code, space.getId())) {
            throw new DuplicateSpaceCodeException();
        }

        space.updateDetails(
                code,
                command.description(),
                command.spaceType(),
                command.hourlyRate(),
                command.dailyRate()
        );
        return spaceRepository.save(space);
    }
}
