package com.edu.parking_api.parkings.domain.repository;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParkingRepository {

    Parking save(Parking parking);

    // Un estacionamiento de otra empresa no se encuentra: el ámbito es parte de la búsqueda.
    Optional<Parking> findByIdAndCompanyId(UUID id, UUID companyId);

    // Sin ámbito de empresa: solo para consultas de cara al cliente (disponibilidad, reservas propias).
    Optional<Parking> findById(UUID id);

    // Lectura en lote, sin ámbito de empresa: para completar listados de reservas con el nombre del estacionamiento.
    List<Parking> findAllById(Collection<UUID> ids);

    // status null devuelve estacionamientos de cualquier estado. Orden: más recientes primero.
    PageResult<Parking> findByCompanyId(UUID companyId, ParkingStatus status, int page, int size);
}
