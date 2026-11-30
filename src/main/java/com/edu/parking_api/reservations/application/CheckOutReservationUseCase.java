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

/**
 * Registra la salida del vehículo: IN_PROGRESS pasa a COMPLETED. Si sale después del fin reservado, el total
 * se recalcula hasta la hora real; el saldo resultante se cobra con el registro de pago.
 */
@Service
public class CheckOutReservationUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ReservationLookup reservationLookup;
    private final ReservationRepository reservationRepository;
    private final ReservationDetailsAssembler assembler;
    private final Clock clock;

    public CheckOutReservationUseCase(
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
        reservation.checkOut(clock.instant());
        return assembler.forCompany(reservationRepository.save(reservation), companyId);
    }
}
