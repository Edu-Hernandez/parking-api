package com.edu.parking_api.spaces.domain.repository;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ParkingSpaceRepository {

    ParkingSpace save(ParkingSpace space);

    List<ParkingSpace> saveAll(List<ParkingSpace> spaces);

    // Un espacio de otro estacionamiento no se encuentra: el ámbito es parte de la búsqueda.
    Optional<ParkingSpace> findByIdAndParkingId(UUID id, UUID parkingId);

    // El código llega ya normalizado; la unicidad es por estacionamiento.
    boolean existsByParkingIdAndCode(UUID parkingId, String code);

    Set<String> findExistingCodesByParkingIdAndCodeIn(UUID parkingId, Collection<String> codes);

    boolean existsByParkingIdAndCodeAndIdNot(UUID parkingId, String code, UUID id);

    // Lectura en lote, sin ámbito de estacionamiento: para completar listados de reservas con el código de la plaza.
    List<ParkingSpace> findAllById(Collection<UUID> ids);

    // Sin paginar: un estacionamiento tiene un número acotado de plazas. status y spaceType null no filtran.
    // Orden: por código ascendente.
    List<ParkingSpace> findAllByParkingId(UUID parkingId, SpaceStatus status, SpaceType spaceType);

    // status y spaceType null no filtran. Orden: por código ascendente.
    PageResult<ParkingSpace> findByParkingId(
            UUID parkingId, SpaceStatus status, SpaceType spaceType, int page, int size);
}
