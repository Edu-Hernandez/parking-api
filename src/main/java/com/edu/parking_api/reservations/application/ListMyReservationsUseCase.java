package com.edu.parking_api.reservations.application;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.common.Paging;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.repository.ReservationFilter;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Historial de reservas del usuario autenticado: las más recientes primero, con filtros y paginación. */
@Service
public class ListMyReservationsUseCase {

    private final ReservationRepository reservationRepository;
    private final ReservationDetailsAssembler assembler;

    public ListMyReservationsUseCase(ReservationRepository reservationRepository, ReservationDetailsAssembler assembler) {
        this.reservationRepository = reservationRepository;
        this.assembler = assembler;
    }

    // Page y size fuera de rango se ajustan en vez de fallar.
    public PageResult<ReservationDetails> execute(UUID actorId, ReservationFilter filter, int page, int size) {
        int safePage = Paging.page(page);
        int safeSize = Paging.size(size);

        PageResult<Reservation> result = reservationRepository.findByUserId(actorId, filter, safePage, safeSize);
        return new PageResult<>(assembler.forOwner(result.items()), safePage, safeSize, result.totalItems());
    }
}
