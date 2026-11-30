package com.edu.parking_api.reservations.application;

import com.edu.parking_api.reservations.domain.exception.ReservationNotFoundException;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Carga una reserva dentro del ámbito de quien la pide. Una reserva ajena (de otro usuario o de otra empresa)
 * responde como inexistente, para no revelar que existe.
 */
@Component
public class ReservationLookup {

    private final ReservationRepository reservationRepository;

    public ReservationLookup(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    public Reservation ofOwner(UUID reservationId, UUID userId) {
        return reservationRepository.findByIdAndUserId(reservationId, userId)
                .orElseThrow(ReservationNotFoundException::new);
    }

    public Reservation ofCompany(UUID reservationId, UUID companyId) {
        return reservationRepository.findByIdAndCompanyId(reservationId, companyId)
                .orElseThrow(ReservationNotFoundException::new);
    }
}
