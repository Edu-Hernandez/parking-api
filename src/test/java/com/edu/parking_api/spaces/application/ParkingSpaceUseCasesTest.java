package com.edu.parking_api.spaces.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.common.Paging;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.exception.CompanyNotActiveException;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotActiveException;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.spaces.application.dto.ChangeSpaceStatusCommand;
import com.edu.parking_api.spaces.application.dto.CreateSpaceCommand;
import com.edu.parking_api.spaces.application.dto.CreateSpacesBatchCommand;
import com.edu.parking_api.spaces.application.dto.UpdateSpaceCommand;
import com.edu.parking_api.spaces.domain.exception.DuplicateSpaceCodeException;
import com.edu.parking_api.spaces.domain.exception.ParkingSpaceNotFoundException;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.ParkingSpacePermissions;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import com.edu.parking_api.support.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ParkingSpaceUseCasesTest {

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID otherParkingId = UUID.randomUUID();
    private final UUID spaceId = UUID.randomUUID();

    private CompanyPermissionGuard guard;
    private CompanyRepository companyRepository;
    private ParkingRepository parkingRepository;
    private ParkingSpaceRepository spaceRepository;

    private CreateSpaceUseCase create;
    private CreateSpacesBatchUseCase createBatch;
    private GetSpaceUseCase get;
    private ListSpacesUseCase list;
    private UpdateSpaceUseCase update;
    private ChangeSpaceStatusUseCase changeStatus;

    @BeforeEach
    void setUp() {
        guard = mock(CompanyPermissionGuard.class);
        companyRepository = mock(CompanyRepository.class);
        parkingRepository = mock(ParkingRepository.class);
        spaceRepository = mock(ParkingSpaceRepository.class);
        when(spaceRepository.save(any(ParkingSpace.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(spaceRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(spaceRepository.findExistingCodesByParkingIdAndCodeIn(any(), any())).thenReturn(Set.of());
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        when(parkingRepository.findByIdAndCompanyId(parkingId, companyId))
                .thenReturn(Optional.of(Fixtures.parking(parkingId, companyId, "Sede", ParkingStatus.ACTIVE)));

        CompanyLookup companyLookup = new CompanyLookup(companyRepository);
        ParkingLookup parkingLookup = new ParkingLookup(parkingRepository);
        ParkingSpaceLookup spaceLookup = new ParkingSpaceLookup(spaceRepository);

        create = new CreateSpaceUseCase(guard, companyLookup, parkingLookup, spaceRepository);
        createBatch = new CreateSpacesBatchUseCase(guard, companyLookup, parkingLookup, spaceRepository);
        get = new GetSpaceUseCase(guard, companyLookup, parkingLookup, spaceLookup);
        list = new ListSpacesUseCase(guard, companyLookup, parkingLookup, spaceRepository);
        update = new UpdateSpaceUseCase(guard, companyLookup, parkingLookup, spaceLookup, spaceRepository);
        changeStatus = new ChangeSpaceStatusUseCase(guard, companyLookup, parkingLookup, spaceLookup, spaceRepository);
    }

    // ---- Permisos ----

    @Test
    void everyUseCaseRejectsActorWithoutPermissionBeforeTouchingRepositories() {
        doThrow(new PermissionDeniedException()).when(guard).require(eq(actorId), eq(companyId), anyString());

        assertThrows(PermissionDeniedException.class, () -> create.execute(actorId, createCommand("A1")));
        assertThrows(PermissionDeniedException.class, () -> get.execute(actorId, companyId, parkingId, spaceId));
        assertThrows(PermissionDeniedException.class,
                () -> list.execute(actorId, companyId, parkingId, null, null, 0, 20));
        assertThrows(PermissionDeniedException.class, () -> update.execute(actorId, updateCommand("A1")));
        assertThrows(PermissionDeniedException.class, () -> changeStatus.execute(actorId, statusCommand()));

        verifyNoInteractions(companyRepository, parkingRepository, spaceRepository);
    }

    @Test
    void eachOperationRequiresItsOwnPermission() {
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId)).thenReturn(Optional.of(existing()));

        create.execute(actorId, createCommand("A1"));
        verify(guard).require(actorId, companyId, ParkingSpacePermissions.CREATE);

        get.execute(actorId, companyId, parkingId, spaceId);
        verify(guard).require(actorId, companyId, ParkingSpacePermissions.VIEW);

        update.execute(actorId, updateCommand("A1"));
        verify(guard).require(actorId, companyId, ParkingSpacePermissions.UPDATE);

        changeStatus.execute(actorId, statusCommand());
        verify(guard).require(actorId, companyId, ParkingSpacePermissions.CHANGE_STATUS);
    }

    // ---- Alta y unicidad (parking_id, code) ----

    @Test
    void createNormalizesCodeStartsAvailableAndBelongsToTheParking() {
        ParkingSpace created = create.execute(actorId, createCommand(" a-01 "));

        assertEquals("A-01", created.getCode());
        assertEquals(parkingId, created.getParkingId());
        assertEquals(SpaceStatus.AVAILABLE, created.getStatus());
        verify(spaceRepository).existsByParkingIdAndCode(parkingId, "A-01");
        verify(spaceRepository).save(created);
    }

    @Test
    void createRejectsDuplicateCodeInTheSameParkingIgnoringCase() {
        when(spaceRepository.existsByParkingIdAndCode(parkingId, "A-01")).thenReturn(true);

        assertThrows(DuplicateSpaceCodeException.class, () -> create.execute(actorId, createCommand("a-01")));

        verify(spaceRepository, never()).save(any());
    }

    @Test
    void sameCodeIsAllowedInAnotherParking() {
        UUID anotherParking = UUID.randomUUID();
        when(parkingRepository.findByIdAndCompanyId(anotherParking, companyId))
                .thenReturn(Optional.of(Fixtures.parking(anotherParking, companyId, "Otra", ParkingStatus.ACTIVE)));
        when(spaceRepository.existsByParkingIdAndCode(parkingId, "A-01")).thenReturn(true);

        ParkingSpace created = create.execute(actorId, new CreateSpaceCommand(
                companyId, anotherParking, "A-01", null, SpaceType.CAR, BigDecimal.ONE, null));

        assertEquals(anotherParking, created.getParkingId());
        verify(spaceRepository).existsByParkingIdAndCode(anotherParking, "A-01");
    }

    @Test
    void createRequiresActiveCompanyAndActiveParking() {
        UUID inactiveCompany = UUID.randomUUID();
        when(companyRepository.findById(inactiveCompany))
                .thenReturn(Optional.of(Fixtures.company(inactiveCompany, "Cerrada", CompanyStatus.INACTIVE)));
        assertThrows(CompanyNotActiveException.class, () -> create.execute(actorId, new CreateSpaceCommand(
                inactiveCompany, parkingId, "A1", null, SpaceType.CAR, BigDecimal.ONE, null)));

        UUID inactiveParking = UUID.randomUUID();
        when(parkingRepository.findByIdAndCompanyId(inactiveParking, companyId))
                .thenReturn(Optional.of(Fixtures.parking(inactiveParking, companyId, "Cerrado", ParkingStatus.INACTIVE)));
        assertThrows(ParkingNotActiveException.class, () -> create.execute(actorId, new CreateSpaceCommand(
                companyId, inactiveParking, "A1", null, SpaceType.CAR, BigDecimal.ONE, null)));

        verify(spaceRepository, never()).save(any());
    }

    @Test
    void parkingOfAnotherCompanyIsReportedAsNotFound() {
        when(parkingRepository.findByIdAndCompanyId(otherParkingId, companyId)).thenReturn(Optional.empty());

        assertThrows(ParkingNotFoundException.class, () -> create.execute(actorId, new CreateSpaceCommand(
                companyId, otherParkingId, "A1", null, SpaceType.CAR, BigDecimal.ONE, null)));
        assertThrows(ParkingNotFoundException.class,
                () -> get.execute(actorId, companyId, otherParkingId, spaceId));
        assertThrows(ParkingNotFoundException.class,
                () -> list.execute(actorId, companyId, otherParkingId, null, null, 0, 20));

        verifyNoInteractions(spaceRepository);
    }

    // ---- Edición ----

    @Test
    void updateReplacesDetailsWithoutChangingStatus() {
        ParkingSpace space = existing();
        space.changeStatus(SpaceStatus.MAINTENANCE);
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId)).thenReturn(Optional.of(space));

        ParkingSpace updated = update.execute(actorId, new UpdateSpaceCommand(
                companyId, parkingId, spaceId, " b2 ", "Techada", SpaceType.MOTORCYCLE, null, new BigDecimal("15")));

        assertEquals("B2", updated.getCode());
        assertEquals(SpaceType.MOTORCYCLE, updated.getSpaceType());
        assertEquals(SpaceStatus.MAINTENANCE, updated.getStatus());
        verify(spaceRepository).existsByParkingIdAndCodeAndIdNot(parkingId, "B2", spaceId);
        verify(spaceRepository).save(updated);
    }

    @Test
    void updateKeepingItsOwnCodeIsNotADuplicate() {
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId)).thenReturn(Optional.of(existing()));
        // Otro espacio con el mismo código no existe: la consulta excluye al propio id.
        when(spaceRepository.existsByParkingIdAndCodeAndIdNot(parkingId, "A1", spaceId)).thenReturn(false);

        assertDoesNotThrow(() -> update.execute(actorId, updateCommand("a1")));
    }

    @Test
    void updateRejectsCodeUsedByAnotherSpaceOfTheParking() {
        ParkingSpace space = existing();
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId)).thenReturn(Optional.of(space));
        when(spaceRepository.existsByParkingIdAndCodeAndIdNot(parkingId, "B2", spaceId)).thenReturn(true);

        assertThrows(DuplicateSpaceCodeException.class, () -> update.execute(actorId, updateCommand("b2")));

        assertEquals("A1", space.getCode());
        verify(spaceRepository, never()).save(any());
    }

    @Test
    void updateOfSpaceFromAnotherParkingIsNotFound() {
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId)).thenReturn(Optional.empty());

        assertThrows(ParkingSpaceNotFoundException.class, () -> update.execute(actorId, updateCommand("A1")));
        assertThrows(ParkingSpaceNotFoundException.class, () -> get.execute(actorId, companyId, parkingId, spaceId));
        assertThrows(ParkingSpaceNotFoundException.class, () -> changeStatus.execute(actorId, statusCommand()));
    }

    // ---- Estado administrativo: no es disponibilidad ----

    @Test
    void changeStatusOnlyTouchesTheAdministrativeStatusAndNeverDeletes() {
        ParkingSpace space = existing();
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId)).thenReturn(Optional.of(space));

        ParkingSpace maintenance = changeStatus.execute(actorId, statusCommand());
        assertEquals(SpaceStatus.MAINTENANCE, maintenance.getStatus());
        assertEquals("A1", maintenance.getCode());
        assertEquals(SpaceType.CAR, maintenance.getSpaceType());
        assertEquals(new BigDecimal("5.00"), maintenance.getHourlyRate());

        assertEquals(SpaceStatus.INACTIVE, changeStatus.execute(actorId,
                new ChangeSpaceStatusCommand(companyId, parkingId, spaceId, SpaceStatus.INACTIVE)).getStatus());
        assertEquals(SpaceStatus.AVAILABLE, changeStatus.execute(actorId,
                new ChangeSpaceStatusCommand(companyId, parkingId, spaceId, SpaceStatus.AVAILABLE)).getStatus());

        // El puerto no ofrece borrado ni consulta reservas: solo busca y guarda.
        verify(spaceRepository, times(3)).findByIdAndParkingId(spaceId, parkingId);
        verify(spaceRepository, times(3)).save(space);
        verifyNoMoreInteractions(spaceRepository);
    }

    @Test
    void changeStatusIsAllowedWhenCompanyIsInactiveSoSpacesCanBeClosed() {
        UUID inactiveCompany = UUID.randomUUID();
        when(companyRepository.findById(inactiveCompany))
                .thenReturn(Optional.of(Fixtures.company(inactiveCompany, "Cerrada", CompanyStatus.INACTIVE)));
        when(parkingRepository.findByIdAndCompanyId(parkingId, inactiveCompany))
                .thenReturn(Optional.of(Fixtures.parking(parkingId, inactiveCompany, "Sede", ParkingStatus.ACTIVE)));
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId)).thenReturn(Optional.of(existing()));

        ParkingSpace closed = changeStatus.execute(actorId,
                new ChangeSpaceStatusCommand(inactiveCompany, parkingId, spaceId, SpaceStatus.INACTIVE));

        assertEquals(SpaceStatus.INACTIVE, closed.getStatus());
    }

    // ---- Listado ----

    @Test
    void listClampsPageAndSizeAndScopesByParking() {
        when(spaceRepository.findByParkingId(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 100, 0));

        list.execute(actorId, companyId, parkingId, SpaceStatus.MAINTENANCE, SpaceType.CAR, -5, 5000);
        verify(spaceRepository).findByParkingId(
                parkingId, SpaceStatus.MAINTENANCE, SpaceType.CAR, 0, Paging.MAX_PAGE_SIZE);

        list.execute(actorId, companyId, parkingId, null, null, 2, 0);
        verify(spaceRepository).findByParkingId(parkingId, null, null, 2, 1);
    }

    // ---- Alta en lote ----

    @Test
    void createBatchNormalizesCodesAndSavesAllAtOnce() {
        CreateSpacesBatchCommand command = new CreateSpacesBatchCommand(companyId, parkingId, List.of(
                batchItem(" a-01 "),
                batchItem("a-02")
        ));

        List<ParkingSpace> created = createBatch.execute(actorId, command);

        assertEquals(2, created.size());
        assertEquals("A-01", created.get(0).getCode());
        assertEquals("A-02", created.get(1).getCode());
        verify(spaceRepository).findExistingCodesByParkingIdAndCodeIn(parkingId, Set.of("A-01", "A-02"));
        verify(spaceRepository).saveAll(anyList());
    }

    @Test
    void createBatchRejectsDuplicateCodesInsideRequest() {
        CreateSpacesBatchCommand command = new CreateSpacesBatchCommand(companyId, parkingId, List.of(
                batchItem("a-01"),
                batchItem(" A-01 ")
        ));

        assertThrows(DuplicateSpaceCodeException.class, () -> createBatch.execute(actorId, command));
        verify(spaceRepository, never()).saveAll(anyList());
    }

    @Test
    void createBatchRejectsCodesAlreadyStoredInParking() {
        when(spaceRepository.findExistingCodesByParkingIdAndCodeIn(parkingId, Set.of("A-01", "A-02")))
                .thenReturn(Set.of("A-02"));

        CreateSpacesBatchCommand command = new CreateSpacesBatchCommand(companyId, parkingId, List.of(
                batchItem("A-01"),
                batchItem("A-02")
        ));

        assertThrows(DuplicateSpaceCodeException.class, () -> createBatch.execute(actorId, command));
        verify(spaceRepository, never()).saveAll(anyList());
    }

    @Test
    void createBatchRejectsEmptyList() {
        CreateSpacesBatchCommand command = new CreateSpacesBatchCommand(companyId, parkingId, List.of());

        assertThrows(InvalidInputException.class, () -> createBatch.execute(actorId, command));
        verify(spaceRepository, never()).saveAll(anyList());
    }

    private CreateSpacesBatchCommand.SpaceItem batchItem(String code) {
        return new CreateSpacesBatchCommand.SpaceItem(code, null, SpaceType.CAR, new BigDecimal("5.00"), null);
    }

    private CreateSpaceCommand createCommand(String code) {
        return new CreateSpaceCommand(companyId, parkingId, code, null, SpaceType.CAR, new BigDecimal("5.00"), null);
    }

    private UpdateSpaceCommand updateCommand(String code) {
        return new UpdateSpaceCommand(companyId, parkingId, spaceId, code, null, SpaceType.CAR,
                new BigDecimal("5.00"), null);
    }

    private ChangeSpaceStatusCommand statusCommand() {
        return new ChangeSpaceStatusCommand(companyId, parkingId, spaceId, SpaceStatus.MAINTENANCE);
    }

    private ParkingSpace existing() {
        return Fixtures.space(spaceId, parkingId, "A1", SpaceStatus.AVAILABLE);
    }
}
