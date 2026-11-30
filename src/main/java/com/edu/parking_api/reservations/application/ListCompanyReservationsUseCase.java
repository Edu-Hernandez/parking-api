package com.edu.parking_api.reservations.application;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.common.Paging;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.repository.ReservationFilter;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Reservas de los estacionamientos de la empresa, las que empiezan más tarde primero, con filtros y paginación.
 * Incluye los datos básicos del cliente de mostrador; los usuarios de la plataforma no se identifican.
 */
@Service
public class ListCompanyReservationsUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ReservationRepository reservationRepository;
    private final ReservationDetailsAssembler assembler;

    public ListCompanyReservationsUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ReservationRepository reservationRepository,
            ReservationDetailsAssembler assembler) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.reservationRepository = reservationRepository;
        this.assembler = assembler;
    }

    // Page y size fuera de rango se ajustan en vez de fallar.
    public PageResult<ReservationDetails> execute(
            UUID actorId, UUID companyId, ReservationFilter filter, int page, int size) {
        permissionGuard.require(actorId, companyId, ReservationPermissions.VIEW);
        companyLookup.requireExists(companyId);
        if (filter.parkingId() != null) {
            // Un estacionamiento de otra empresa responde 404 en vez de una lista vacía.
            parkingLookup.get(filter.parkingId(), companyId);
        }

        int safePage = Paging.page(page);
        int safeSize = Paging.size(size);
        PageResult<Reservation> result = reservationRepository.findByCompanyId(companyId, filter, safePage, safeSize);
        return new PageResult<>(assembler.forCompany(result.items(), companyId), safePage, safeSize, result.totalItems());
    }
}
