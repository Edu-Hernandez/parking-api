package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

/** El cliente no se presentó: CONFIRMED pasa a NO_SHOW, solo después del inicio, y la plaza queda libre. */
@Service
public class MarkNoShowUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ReservationLookup reservationLookup;
    private final ReservationRepository reservationRepository;
    private final ReservationDetailsAssembler assembler;
    private final Clock clock;

    public MarkNoShowUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ReservationLookup reservationLookup,
            ReservationRepository reservationRepository,
            ReservationDetailsAssembler assembler,
            Clock clock) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.reservationLookup = reservationLookup;
        this.reservationRepository = reservationRepository;
        this.assembler = assembler;
        this.clock = clock;
    }

    public ReservationDetails execute(UUID actorId, UUID companyId, UUID reservationId) {
        permissionGuard.require(actorId, companyId, ReservationPermissions.CHECK_IN_OUT);
        companyLookup.requireActive(companyId);

        Reservation reservation = reservationLookup.ofCompany(reservationId, companyId);
        reservation.markNoShow(clock.instant());
        return assembler.forCompany(reservationRepository.save(reservation), companyId);
    }
}
