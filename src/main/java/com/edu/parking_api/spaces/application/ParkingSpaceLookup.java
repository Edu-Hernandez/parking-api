package com.edu.parking_api.spaces.application;

import com.edu.parking_api.spaces.domain.exception.ParkingSpaceNotFoundException;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Carga un espacio dentro de su estacionamiento, siempre después de autorizar al actor
 * y de resolver el estacionamiento dentro de la empresa.
 */
@Component
public class ParkingSpaceLookup {

    private final ParkingSpaceRepository spaceRepository;

    public ParkingSpaceLookup(ParkingSpaceRepository spaceRepository) {
        this.spaceRepository = spaceRepository;
    }

    public ParkingSpace get(UUID spaceId, UUID parkingId) {
        return spaceRepository.findByIdAndParkingId(spaceId, parkingId)
                .orElseThrow(ParkingSpaceNotFoundException::new);
    }
}
