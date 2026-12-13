package com.edu.parking_api.parkings.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.domain.model.ParkingLayout;
import com.edu.parking_api.parkings.domain.model.ParkingPermissions;
import com.edu.parking_api.parkings.domain.repository.ParkingLayoutRepository;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SaveParkingLayoutUseCaseTest {

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID spaceId = UUID.randomUUID();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private CompanyPermissionGuard permissionGuard;
    private CompanyLookup companyLookup;
    private ParkingLookup parkingLookup;
    private ParkingSpaceRepository spaceRepository;
    private ParkingLayoutRepository layoutRepository;
    private SaveParkingLayoutUseCase useCase;

    @BeforeEach
    void setUp() {
        permissionGuard = mock(CompanyPermissionGuard.class);
        companyLookup = mock(CompanyLookup.class);
        parkingLookup = mock(ParkingLookup.class);
        spaceRepository = mock(ParkingSpaceRepository.class);
        layoutRepository = mock(ParkingLayoutRepository.class);

        useCase = new SaveParkingLayoutUseCase(
                permissionGuard, companyLookup, parkingLookup, spaceRepository, layoutRepository, objectMapper);

        when(spaceRepository.findAllByParkingId(parkingId, null, null)).thenReturn(List.of(
                ParkingSpace.reconstitute(
                        spaceId, parkingId, "A-01", null, SpaceType.CAR,
                        BigDecimal.TEN, null, SpaceStatus.AVAILABLE, Instant.now(), Instant.now())
        ));
        when(layoutRepository.save(any(ParkingLayout.class))).thenAnswer(inv -> {
            ParkingLayout l = inv.getArgument(0);
            return new ParkingLayout(l.parkingId(), l.schemaVersion(), l.layoutJson(), Instant.now());
        });
    }

    @Test
    void savesValidLayoutWithLinkedSpace() {
        JsonNode doc = objectMapper.readTree("""
                {"schemaVersion":1,"elements":[{"id":"el-1","kind":"parking-space","spaceId":"%s"}]}
                """.formatted(spaceId));

        ParkingLayout saved = useCase.execute(actorId, companyId, parkingId, doc);

        assertEquals(parkingId, saved.parkingId());
        assertEquals(1, saved.schemaVersion());
        verify(layoutRepository).save(any(ParkingLayout.class));
    }

    @Test
    void rejectsForeignSpaceId() {
        UUID foreignId = UUID.randomUUID();
        JsonNode doc = objectMapper.readTree("""
                {"schemaVersion":1,"elements":[{"id":"el-1","kind":"parking-space","spaceId":"%s"}]}
                """.formatted(foreignId));

        assertThrows(InvalidInputException.class, () -> useCase.execute(actorId, companyId, parkingId, doc));
        verifyNoInteractions(layoutRepository);
    }

    @Test
    void rejectsDuplicateSpaceIdInSameLayout() {
        JsonNode doc = objectMapper.readTree("""
                {"schemaVersion":1,"elements":[
                  {"id":"el-1","kind":"parking-space","spaceId":"%s"},
                  {"id":"el-2","kind":"parking-space","spaceId":"%s"}
                ]}
                """.formatted(spaceId, spaceId));

        assertThrows(InvalidInputException.class, () -> useCase.execute(actorId, companyId, parkingId, doc));
        verifyNoInteractions(layoutRepository);
    }

    @Test
    void rejectsUnsupportedSchemaVersion() {
        JsonNode doc = objectMapper.readTree("""
                {"schemaVersion":2,"elements":[]}
                """);

        assertThrows(InvalidInputException.class, () -> useCase.execute(actorId, companyId, parkingId, doc));
        verifyNoInteractions(layoutRepository);
    }

    @Test
    void requiresParkingUpdatePermission() {
        doThrow(new PermissionDeniedException())
                .when(permissionGuard).require(actorId, companyId, ParkingPermissions.UPDATE);
        JsonNode doc = objectMapper.readTree("""
                {"schemaVersion":1,"elements":[]}
                """);

        assertThrows(PermissionDeniedException.class, () -> useCase.execute(actorId, companyId, parkingId, doc));
        verifyNoInteractions(layoutRepository);
    }
}
