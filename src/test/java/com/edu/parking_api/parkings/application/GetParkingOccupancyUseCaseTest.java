package com.edu.parking_api.parkings.application;

import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.GetParkingOccupancyUseCase.OccupancyResult;
import com.edu.parking_api.parkings.domain.model.SpaceOperationalStatus;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy.ActiveReservationSummary;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GetParkingOccupancyUseCaseTest {

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();

    private ParkingSpaceRepository spaceRepository;
    private SpaceOccupancy spaceOccupancy;
    private GetParkingOccupancyUseCase useCase;

    @BeforeEach
    void setUp() {
        spaceRepository = mock(ParkingSpaceRepository.class);
        spaceOccupancy = mock(SpaceOccupancy.class);
        useCase = new GetParkingOccupancyUseCase(
                mock(CompanyPermissionGuard.class),
                mock(ParkingLookup.class),
                spaceRepository,
                spaceOccupancy);
    }

    @Test
    void computesOperationalStatusForAllSpaces() {
        UUID freeId = UUID.randomUUID();
        UUID occupiedId = UUID.randomUUID();
        UUID reservedId = UUID.randomUUID();
        UUID maintId = UUID.randomUUID();
        UUID inactiveId = UUID.randomUUID();
        Instant now = Instant.now();

        when(spaceRepository.findAllByParkingId(parkingId, null, null)).thenReturn(List.of(
                space(freeId, "A-01", SpaceStatus.AVAILABLE),
                space(occupiedId, "A-02", SpaceStatus.AVAILABLE),
                space(reservedId, "A-03", SpaceStatus.AVAILABLE),
                space(maintId, "A-04", SpaceStatus.MAINTENANCE),
                space(inactiveId, "A-05", SpaceStatus.INACTIVE)
        ));
        when(spaceOccupancy.findActiveReservationsAt(parkingId, now)).thenReturn(List.of(
                new ActiveReservationSummary(UUID.randomUUID(), occupiedId, ReservationStatus.IN_PROGRESS, "ABC123", now, now.plusSeconds(3600)),
                new ActiveReservationSummary(UUID.randomUUID(), reservedId, ReservationStatus.CONFIRMED, "XYZ789", now, now.plusSeconds(3600))
        ));

        OccupancyResult result = useCase.execute(actorId, companyId, parkingId, now);

        assertEquals(5, result.spaces().size());
        assertEquals(SpaceOperationalStatus.FREE, result.spaces().get(0).operationalStatus());
        assertEquals(SpaceOperationalStatus.OCCUPIED, result.spaces().get(1).operationalStatus());
        assertEquals("ABC123", result.spaces().get(1).activeReservation().licensePlate());
        assertEquals(SpaceOperationalStatus.RESERVED, result.spaces().get(2).operationalStatus());
        assertEquals(SpaceOperationalStatus.MAINTENANCE, result.spaces().get(3).operationalStatus());
        assertEquals(SpaceOperationalStatus.INACTIVE, result.spaces().get(4).operationalStatus());
    }

    private ParkingSpace space(UUID id, String code, SpaceStatus status) {
        return ParkingSpace.reconstitute(
                id, parkingId, code, null, SpaceType.CAR,
                BigDecimal.TEN, null, status, Instant.now(), Instant.now());
    }
}
