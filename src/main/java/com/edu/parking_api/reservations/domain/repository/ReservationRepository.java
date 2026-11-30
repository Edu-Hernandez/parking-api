package com.edu.parking_api.reservations.domain.repository;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.reservations.domain.model.Reservation;

import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository {

    /**
     * Guarda y escribe en la base en el acto. Si la plaza ya tiene una reserva bloqueante que se solapa
     * (incluida una que llegó a la vez), lanza {@code SpaceNotAvailableException}. Si la reserva cambió
     * mientras se procesaba, falla por bloqueo optimista.
     */
    Reservation save(Reservation reservation);

    // Una reserva ajena no se encuentra: el dueño es parte de la búsqueda.
    Optional<Reservation> findByIdAndUserId(UUID id, UUID userId);

    // Una reserva de otra empresa no se encuentra: la empresa del estacionamiento es parte de la búsqueda.
    Optional<Reservation> findByIdAndCompanyId(UUID id, UUID companyId);

    // Orden: la que empieza más tarde primero.
    PageResult<Reservation> findByUserId(UUID userId, ReservationFilter filter, int page, int size);

    // Orden: la que empieza más tarde primero. El filtro por estacionamiento solo admite los de la empresa.
    PageResult<Reservation> findByCompanyId(UUID companyId, ReservationFilter filter, int page, int size);
}
