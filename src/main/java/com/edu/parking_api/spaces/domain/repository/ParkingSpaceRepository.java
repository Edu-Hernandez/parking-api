package com.edu.parking_api.spaces.domain.repository;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;

import java.util.Optional;
import java.util.UUID;

public interface ParkingSpaceRepository {

    ParkingSpace save(ParkingSpace space);

    // Un espacio de otro estacionamiento no se encuentra: el ámbito es parte de la búsqueda.
    Optional<ParkingSpace> findByIdAndParkingId(UUID id, UUID parkingId);

    // El código llega ya normalizado; la unicidad es por estacionamiento.
    boolean existsByParkingIdAndCode(UUID parkingId, String code);

    boolean existsByParkingIdAndCodeAndIdNot(UUID parkingId, String code, UUID id);

    // status y spaceType null no filtran. Orden: por código ascendente.
    PageResult<ParkingSpace> findByParkingId(
            UUID parkingId, SpaceStatus status, SpaceType spaceType, int page, int size);
}
