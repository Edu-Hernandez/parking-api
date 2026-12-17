package com.edu.parking_api.spaces.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotActiveException;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.spaces.application.dto.CreateSpacesBatchCommand;
import com.edu.parking_api.spaces.domain.exception.DuplicateSpaceCodeException;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CreateSpacesBatchUseCase {

    public static final int MAX_BATCH_SIZE = 100;

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceRepository spaceRepository;

    public CreateSpacesBatchUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingSpaceRepository spaceRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.spaceRepository = spaceRepository;
    }

    @Transactional
    public List<ParkingSpace> execute(UUID actorId, CreateSpacesBatchCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, ParkingSpacePermissions.CREATE);
        companyLookup.requireActive(companyId);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);
        if (parking.getStatus() != ParkingStatus.ACTIVE) {
            throw new ParkingNotActiveException();
        }

        List<CreateSpacesBatchCommand.SpaceItem> items = command.spaces();
        if (items == null || items.isEmpty()) {
            throw new InvalidInputException("Debe indicar al menos un espacio para crear");
        }
        if (items.size() > MAX_BATCH_SIZE) {
            throw new InvalidInputException("No se pueden crear más de " + MAX_BATCH_SIZE + " espacios a la vez");
        }

        List<ParkingSpace> spacesToCreate = new ArrayList<>(items.size());
        Set<String> seenCodes = new LinkedHashSet<>(items.size());
        Set<String> duplicateInBatch = new LinkedHashSet<>();

        for (CreateSpacesBatchCommand.SpaceItem item : items) {
            if (item == null) {
                throw new InvalidInputException("Cada espacio del lote es obligatorio");
            }
            ParkingSpace space = ParkingSpace.register(
                    parking.getId(),
                    item.code(),
                    item.description(),
                    item.spaceType(),
                    item.hourlyRate(),
                    item.dailyRate()
            );
            if (!seenCodes.add(space.getCode())) {
                duplicateInBatch.add(space.getCode());
            }
            spacesToCreate.add(space);
        }

        if (!duplicateInBatch.isEmpty()) {
            throw new DuplicateSpaceCodeException(
                    "Hay códigos repetidos en la solicitud: " + String.join(", ", duplicateInBatch));
        }

        Set<String> existingCodes = spaceRepository.findExistingCodesByParkingIdAndCodeIn(parking.getId(), seenCodes);
        if (!existingCodes.isEmpty()) {
            String conflictList = existingCodes.stream().sorted().collect(Collectors.joining(", "));
            throw new DuplicateSpaceCodeException(
                    "Ya existen espacios con estos códigos en el estacionamiento: " + conflictList);
        }

        return spaceRepository.saveAll(spacesToCreate);
    }
}
