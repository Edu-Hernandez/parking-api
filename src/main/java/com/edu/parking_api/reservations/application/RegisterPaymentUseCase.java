package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;

/**
 * Registra un cobro en una reserva de la empresa, al ingresar, durante la estadía o al salir. Los cobros se
 * acumulan y no pueden superar el saldo pendiente.
 */
@Service
public class RegisterPaymentUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ReservationLookup reservationLookup;
    private final ReservationRepository reservationRepository;
    private final ReservationDetailsAssembler assembler;
    private final Clock clock;

    public RegisterPaymentUseCase(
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

    public ReservationDetails execute(
            UUID actorId, UUID companyId, UUID reservationId, BigDecimal amount, PaymentMethod method) {
        permissionGuard.require(actorId, companyId, ReservationPermissions.REGISTER_PAYMENT);
        companyLookup.requireActive(companyId);

        Reservation reservation = reservationLookup.ofCompany(reservationId, companyId);
        reservation.registerPayment(amount, method, clock.instant());
        return assembler.forCompany(reservationRepository.save(reservation), companyId);
    }
}
