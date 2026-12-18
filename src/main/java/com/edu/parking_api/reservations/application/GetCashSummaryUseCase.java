package com.edu.parking_api.reservations.application;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.reservations.domain.model.CashSummary;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.repository.CashSummaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class GetCashSummaryUseCase {

    public static final long MAX_RANGE_DAYS = 366;

    private final CompanyPermissionGuard permissionGuard;
    private final ParkingLookup parkingLookup;
    private final CashSummaryRepository cashSummaryRepository;

    public GetCashSummaryUseCase(
            CompanyPermissionGuard permissionGuard,
            ParkingLookup parkingLookup,
            CashSummaryRepository cashSummaryRepository) {
        this.permissionGuard = permissionGuard;
        this.parkingLookup = parkingLookup;
        this.cashSummaryRepository = cashSummaryRepository;
    }

    @Transactional(readOnly = true)
    public CashSummary execute(UUID actorId, UUID companyId, UUID parkingId, Instant from, Instant to) {
        permissionGuard.require(actorId, companyId, ReservationPermissions.VIEW);

        if (from == null || to == null) {
            throw new InvalidInputException("Debe indicar el rango de fechas (from y to)");
        }
        if (!to.isAfter(from)) {
            throw new InvalidInputException("La fecha de fin debe ser posterior a la fecha de inicio");
        }
        if (Duration.between(from, to).compareTo(Duration.ofDays(MAX_RANGE_DAYS)) > 0) {
            throw new InvalidInputException("El rango máximo de consulta es de " + MAX_RANGE_DAYS + " días");
        }

        if (parkingId != null) {
            parkingLookup.get(parkingId, companyId);
        }

        return cashSummaryRepository.summarize(companyId, parkingId, from, to);
    }
}
