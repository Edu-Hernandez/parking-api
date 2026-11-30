package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Detalle de una reserva de la empresa. Una de otra empresa responde 404 como si no existiera. */
@Service
public class GetCompanyReservationUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ReservationLookup reservationLookup;
    private final ReservationDetailsAssembler assembler;

    public GetCompanyReservationUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ReservationLookup reservationLookup,
            ReservationDetailsAssembler assembler) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.reservationLookup = reservationLookup;
        this.assembler = assembler;
    }

    public ReservationDetails execute(UUID actorId, UUID companyId, UUID reservationId) {
        permissionGuard.require(actorId, companyId, ReservationPermissions.VIEW);
        companyLookup.requireExists(companyId);

        return assembler.forCompany(reservationLookup.ofCompany(reservationId, companyId), companyId);
    }
}
