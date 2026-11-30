package com.edu.parking_api.vehicles.application;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.application.dto.UpdateVehicleCommand;
import com.edu.parking_api.vehicles.domain.exception.DuplicateLicensePlateException;
import com.edu.parking_api.vehicles.domain.exception.VehicleInUseException;
import com.edu.parking_api.vehicles.domain.exception.VehicleNotFoundException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import com.edu.parking_api.vehicles.domain.repository.VehicleUsageChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VehicleUseCasesTest {

    private final UUID ownerId = UUID.randomUUID();
    private final UUID otherUserId = UUID.randomUUID();
    private final UUID vehicleId = UUID.randomUUID();

    private VehicleRepository vehicleRepository;
    private VehicleUsageChecker usageChecker;

    private RegisterVehicleUseCase register;
    private GetVehicleUseCase get;
    private ListMyVehiclesUseCase list;
    private UpdateVehicleUseCase update;
    private DeleteVehicleUseCase delete;

    @BeforeEach
    void setUp() {
        vehicleRepository = mock(VehicleRepository.class);
        usageChecker = mock(VehicleUsageChecker.class);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        register = new RegisterVehicleUseCase(vehicleRepository);
        get = new GetVehicleUseCase(vehicleRepository);
        list = new ListMyVehiclesUseCase(vehicleRepository);
        update = new UpdateVehicleUseCase(vehicleRepository);
        delete = new DeleteVehicleUseCase(vehicleRepository, usageChecker);
    }

    // ---- Registro ----

    @Test
    void registerAssociatesTheVehicleToTheAuthenticatedUserAndNormalizesThePlate() {
        Vehicle saved = register.execute(ownerId,
                new RegisterVehicleCommand("abc-123", VehicleType.CAR, "Toyota", null, null));

        assertEquals(ownerId, saved.getUserId());
        assertEquals("ABC123", saved.getLicensePlate());
        verify(vehicleRepository).existsByUserOwnedLicensePlate("ABC123");
    }

    @Test
    void registerRejectsAPlateAlreadyLinkedToAnyUser() {
        when(vehicleRepository.existsByUserOwnedLicensePlate("ABC123")).thenReturn(true);

        assertThrows(DuplicateLicensePlateException.class, () -> register.execute(ownerId,
                new RegisterVehicleCommand("ABC 123", VehicleType.CAR, null, null, null)));

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void registerRejectsInvalidPlateBeforeQueryingTheRepository() {
        assertThrows(InvalidInputException.class, () -> register.execute(ownerId,
                new RegisterVehicleCommand("12", VehicleType.CAR, null, null, null)));

        verifyNoInteractions(vehicleRepository);
    }

    // ---- Consulta ----

    @Test
    void getReturnsOwnVehicle() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, ownerId)).thenReturn(Optional.of(existing()));

        assertEquals(vehicleId, get.execute(ownerId, vehicleId).getId());
    }

    @Test
    void anotherUsersVehicleLooksLikeItDoesNotExist() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, otherUserId)).thenReturn(Optional.empty());

        assertThrows(VehicleNotFoundException.class, () -> get.execute(otherUserId, vehicleId));
    }

    @Test
    void listOnlyAsksForTheActorsVehicles() {
        when(vehicleRepository.findByUserId(ownerId)).thenReturn(List.of(existing()));

        assertEquals(1, list.execute(ownerId).size());
        verify(vehicleRepository).findByUserId(ownerId);
        verifyNoMoreInteractions(vehicleRepository);
    }

    // ---- Edición ----

    @Test
    void updateChangesOwnVehicle() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, ownerId)).thenReturn(Optional.of(existing()));

        Vehicle updated = update.execute(ownerId,
                new UpdateVehicleCommand(vehicleId, "xyz-987", VehicleType.SUV, "Kia", "Sportage", "Negro"));

        assertEquals("XYZ987", updated.getLicensePlate());
        assertEquals(VehicleType.SUV, updated.getVehicleType());
        assertEquals(ownerId, updated.getUserId());
    }

    @Test
    void updateCannotTouchAnotherUsersVehicle() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, otherUserId)).thenReturn(Optional.empty());

        assertThrows(VehicleNotFoundException.class, () -> update.execute(otherUserId,
                new UpdateVehicleCommand(vehicleId, "XYZ987", VehicleType.CAR, null, null, null)));

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void updateRejectsAPlateUsedByAnotherVehicle() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, ownerId)).thenReturn(Optional.of(existing()));
        when(vehicleRepository.existsByUserOwnedLicensePlateAndIdNot("XYZ987", vehicleId)).thenReturn(true);

        assertThrows(DuplicateLicensePlateException.class, () -> update.execute(ownerId,
                new UpdateVehicleCommand(vehicleId, "XYZ987", VehicleType.CAR, null, null, null)));

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void updateExcludesTheVehicleItselfFromTheDuplicateCheck() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, ownerId)).thenReturn(Optional.of(existing()));

        update.execute(ownerId, new UpdateVehicleCommand(vehicleId, "ABC123", VehicleType.CAR, "Otra", null, null));

        verify(vehicleRepository).existsByUserOwnedLicensePlateAndIdNot("ABC123", vehicleId);
    }

    // ---- Borrado ----

    @Test
    void deleteRemovesAVehicleWithoutReservations() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, ownerId)).thenReturn(Optional.of(existing()));
        when(usageChecker.isReferencedByReservations(vehicleId)).thenReturn(false);

        delete.execute(ownerId, vehicleId);

        verify(vehicleRepository).deleteById(vehicleId);
    }

    @Test
    void deleteIsBlockedWhenReservationsReferenceTheVehicle() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, ownerId)).thenReturn(Optional.of(existing()));
        when(usageChecker.isReferencedByReservations(vehicleId)).thenReturn(true);

        assertThrows(VehicleInUseException.class, () -> delete.execute(ownerId, vehicleId));

        verify(vehicleRepository, never()).deleteById(any());
    }

    @Test
    void deleteCannotTouchAnotherUsersVehicle() {
        when(vehicleRepository.findByIdAndUserId(vehicleId, otherUserId)).thenReturn(Optional.empty());

        assertThrows(VehicleNotFoundException.class, () -> delete.execute(otherUserId, vehicleId));

        verifyNoInteractions(usageChecker);
        verify(vehicleRepository, never()).deleteById(any());
    }

    private Vehicle existing() {
        return Vehicle.reconstitute(vehicleId, ownerId, null, null, "ABC123", VehicleType.CAR, "Toyota", null, null, Instant.now());
    }
}
