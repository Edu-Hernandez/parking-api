package com.edu.parking_api.reservations.application;

import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

/** El usuario cancela una reserva suya, solo antes de que empiece. */
@Service
public class CancelMyReservationUseCase {

    private final ReservationLookup reservationLookup;
    private final ReservationRepository reservationRepository;
    private final ReservationDetailsAssembler assembler;
    private final Clock clock;

    public CancelMyReservationUseCase(
            ReservationLookup reservationLookup,
            ReservationRepository reservationRepository,
            ReservationDetailsAssembler assembler,
            Clock clock) {
        this.reservationLookup = reservationLookup;
        this.reservationRepository = reservationRepository;
        this.assembler = assembler;
        this.clock = clock;
    }

    public ReservationDetails execute(UUID actorId, UUID reservationId) {
        Reservation reservation = reservationLookup.ofOwner(reservationId, actorId);
        reservation.cancelByOwner(clock.instant());
        return assembler.forOwner(reservationRepository.save(reservation));
    }
}
