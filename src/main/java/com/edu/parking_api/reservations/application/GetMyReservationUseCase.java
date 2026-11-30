package com.edu.parking_api.reservations.application;

import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Detalle de una reserva propia. Una ajena responde 404 como si no existiera. */
@Service
public class GetMyReservationUseCase {

    private final ReservationLookup reservationLookup;
    private final ReservationDetailsAssembler assembler;

    public GetMyReservationUseCase(ReservationLookup reservationLookup, ReservationDetailsAssembler assembler) {
        this.reservationLookup = reservationLookup;
        this.assembler = assembler;
    }

    public ReservationDetails execute(UUID actorId, UUID reservationId) {
        return assembler.forOwner(reservationLookup.ofOwner(reservationId, actorId));
    }
}
