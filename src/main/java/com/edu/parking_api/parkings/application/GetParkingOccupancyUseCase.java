package com.edu.parking_api.parkings.application;

import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.domain.model.SpaceOperationalStatus;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy.ActiveReservationSummary;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Calcula el estado operativo en vivo de todas las plazas de un estacionamiento en un instante dado.
 */
@Service
public class GetParkingOccupancyUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceRepository spaceRepository;
    private final SpaceOccupancy spaceOccupancy;

    public GetParkingOccupancyUseCase(
            CompanyPermissionGuard permissionGuard,
            ParkingLookup parkingLookup,
            ParkingSpaceRepository spaceRepository,
            SpaceOccupancy spaceOccupancy) {
        this.permissionGuard = permissionGuard;
        this.parkingLookup = parkingLookup;
        this.spaceRepository = spaceRepository;
        this.spaceOccupancy = spaceOccupancy;
    }

    public OccupancyResult execute(UUID actorId, UUID companyId, UUID parkingId, Instant at) {
        permissionGuard.require(actorId, companyId, ParkingSpacePermissions.VIEW);
        parkingLookup.get(parkingId, companyId);

        Instant instant = at != null ? at : Instant.now();
        List<ParkingSpace> spaces = spaceRepository.findAllByParkingId(parkingId, null, null);
        List<ActiveReservationSummary> active = spaceOccupancy.findActiveReservationsAt(parkingId, instant);

        Map<UUID, ActiveReservationSummary> bySpaceId = new HashMap<>();
        for (ActiveReservationSummary summary : active) {
            bySpaceId.putIfAbsent(summary.spaceId(), summary);
        }

        List<SpaceOccupancyItem> items = spaces.stream()
                .map(space -> toItem(space, bySpaceId.get(space.getId())))
                .toList();

        return new OccupancyResult(parkingId, instant, items);
    }

    private static SpaceOccupancyItem toItem(ParkingSpace space, ActiveReservationSummary reservation) {
        SpaceOperationalStatus status = resolveStatus(space.getStatus(), reservation);
        return new SpaceOccupancyItem(
                space.getId(),
                space.getCode(),
                space.getDescription(),
                space.getSpaceType(),
                space.getHourlyRate(),
                space.getDailyRate(),
                space.getStatus(),
                status,
                reservation
        );
    }

    private static SpaceOperationalStatus resolveStatus(SpaceStatus adminStatus, ActiveReservationSummary reservation) {
        if (adminStatus == SpaceStatus.INACTIVE) {
            return SpaceOperationalStatus.INACTIVE;
        }
        if (adminStatus == SpaceStatus.MAINTENANCE) {
            return SpaceOperationalStatus.MAINTENANCE;
        }
        if (reservation == null) {
            return SpaceOperationalStatus.FREE;
        }
        return reservation.status() == ReservationStatus.IN_PROGRESS
                ? SpaceOperationalStatus.OCCUPIED
                : SpaceOperationalStatus.RESERVED;
    }

    public record OccupancyResult(
            UUID parkingId,
            Instant at,
            List<SpaceOccupancyItem> spaces
    ) {}

    public record SpaceOccupancyItem(
            UUID spaceId,
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate,
            SpaceStatus adminStatus,
            SpaceOperationalStatus operationalStatus,
            ActiveReservationSummary activeReservation
    ) {}
}
