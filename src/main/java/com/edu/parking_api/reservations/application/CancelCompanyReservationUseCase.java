package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Un operador cancela una reserva de su empresa mientras no haya ingresado, aunque ya haya empezado. */
@Service
public class CancelCompanyReservationUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ReservationLookup reservationLookup;
    private final ReservationRepository reservationRepository;
    private final ReservationDetailsAssembler assembler;

    public CancelCompanyReservationUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ReservationLookup reservationLookup,
            ReservationRepository reservationRepository,
            ReservationDetailsAssembler assembler) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.reservationLookup = reservationLookup;
        this.reservationRepository = reservationRepository;
        this.assembler = assembler;
    }

    public ReservationDetails execute(UUID actorId, UUID companyId, UUID reservationId) {
        permissionGuard.require(actorId, companyId, ReservationPermissions.CANCEL);
        companyLookup.requireActive(companyId);

        Reservation reservation = reservationLookup.ofCompany(reservationId, companyId);
        reservation.cancelByOperator();
        return assembler.forCompany(reservationRepository.save(reservation), companyId);
    }
}
