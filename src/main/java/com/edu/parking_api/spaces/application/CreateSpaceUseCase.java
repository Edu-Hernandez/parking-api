package com.edu.parking_api.spaces.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotActiveException;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.spaces.application.dto.CreateSpaceCommand;
import com.edu.parking_api.spaces.domain.exception.DuplicateSpaceCodeException;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CreateSpaceUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceRepository spaceRepository;

    public CreateSpaceUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingSpaceRepository spaceRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.spaceRepository = spaceRepository;
    }

    public ParkingSpace execute(UUID actorId, CreateSpaceCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, ParkingSpacePermissions.CREATE);
        companyLookup.requireActive(companyId);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);
        if (parking.getStatus() != ParkingStatus.ACTIVE) {
            throw new ParkingNotActiveException();
        }

        // Se valida y normaliza el código antes de consultar la unicidad.
        ParkingSpace space = ParkingSpace.register(
                parking.getId(),
                command.code(),
                command.description(),
                command.spaceType(),
                command.hourlyRate(),
                command.dailyRate()
        );
        if (spaceRepository.existsByParkingIdAndCode(parking.getId(), space.getCode())) {
            throw new DuplicateSpaceCodeException();
        }
        return spaceRepository.save(space);
    }
}
