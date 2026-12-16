package com.edu.parking_api.parkings.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.parkings.application.GetParkingOccupancyUseCase;
import com.edu.parking_api.parkings.application.GetParkingOccupancyUseCase.OccupancyResult;
import com.edu.parking_api.parkings.application.GetParkingOccupancyUseCase.SpaceOccupancyItem;
import com.edu.parking_api.parkings.domain.model.SpaceOperationalStatus;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy.ActiveReservationSummary;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/companies/{companyId}/parkings/{parkingId}/occupancy")
public class ParkingOccupancyController {

    private final GetParkingOccupancyUseCase getParkingOccupancyUseCase;

    public ParkingOccupancyController(GetParkingOccupancyUseCase getParkingOccupancyUseCase) {
        this.getParkingOccupancyUseCase = getParkingOccupancyUseCase;
    }

    @GetMapping
    public ResponseEntity<ParkingOccupancyResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID parkingId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime at) {
        OccupancyResult result = getParkingOccupancyUseCase.execute(
                actor.id(), companyId, parkingId, at == null ? null : at.toInstant());
        return ResponseEntity.ok(new ParkingOccupancyResponse(
                result.parkingId(),
                result.at(),
                result.spaces().stream().map(ParkingOccupancyController::toSpaceResponse).toList()
        ));
    }

    private static SpaceOccupancyResponse toSpaceResponse(SpaceOccupancyItem item) {
        ActiveReservationSummary r = item.activeReservation();
        return new SpaceOccupancyResponse(
                item.spaceId(),
                item.code(),
                item.description(),
                item.spaceType(),
                item.hourlyRate(),
                item.dailyRate(),
                item.adminStatus(),
                item.operationalStatus(),
                r == null ? null : new ActiveReservationResponse(
                        r.reservationId(), r.licensePlate(), r.startsAt(), r.endsAt())
        );
    }

    public record ParkingOccupancyResponse(
            UUID parkingId,
            Instant at,
            List<SpaceOccupancyResponse> spaces
    ) {}

    public record SpaceOccupancyResponse(
            UUID spaceId,
            String code,
            String description,
            SpaceType spaceType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate,
            SpaceStatus adminStatus,
            SpaceOperationalStatus operationalStatus,
            ActiveReservationResponse activeReservation
    ) {}

    public record ActiveReservationResponse(
            UUID reservationId,
            String licensePlate,
            Instant startsAt,
            Instant endsAt
    ) {}
}
