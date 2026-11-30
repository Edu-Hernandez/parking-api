package com.edu.parking_api.parkings.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.exception.CompanyNotActiveException;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.dto.UpdateParkingPricingCommand;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingPermissions;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.support.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UpdateParkingPricingUseCaseTest {

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();

    private CompanyPermissionGuard guard;
    private CompanyRepository companyRepository;
    private ParkingRepository parkingRepository;
    private UpdateParkingPricingUseCase updatePricing;

    @BeforeEach
    void setUp() {
        guard = mock(CompanyPermissionGuard.class);
        companyRepository = mock(CompanyRepository.class);
        parkingRepository = mock(ParkingRepository.class);
        when(parkingRepository.save(any(Parking.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        when(parkingRepository.findByIdAndCompanyId(parkingId, companyId))
                .thenReturn(Optional.of(Fixtures.parking(parkingId, companyId, "Sede", ParkingStatus.ACTIVE)));

        updatePricing = new UpdateParkingPricingUseCase(
                guard, new CompanyLookup(companyRepository), new ParkingLookup(parkingRepository), parkingRepository);
    }

    @Test
    void savesTheCurrencyAndTheNightPackageUnderTheUpdatePermission() {
        Parking updated = updatePricing.execute(actorId, command("usd", 8));

        verify(guard).require(actorId, companyId, ParkingPermissions.UPDATE);
        assertEquals("USD", updated.getPricing().currency());
        assertEquals(new BigDecimal("5.00"), updated.getPricing().nightPackage().rate());
        assertEquals(LocalTime.of(20, 0), updated.getPricing().nightPackage().start());
        assertEquals(LocalTime.of(8, 0), updated.getPricing().nightPackage().end());
        verify(parkingRepository).save(updated);
    }

    @Test
    void withoutPackageDataTheParkingEndsUpWithoutPackage() {
        updatePricing.execute(actorId, command("PEN", 8));

        Parking updated = updatePricing.execute(actorId, new UpdateParkingPricingCommand(
                companyId, parkingId, "PEN", null, null, null));

        assertFalse(updated.getPricing().hasNightPackage());
    }

    @Test
    void rejectsAnActorWithoutPermissionBeforeTouchingRepositories() {
        doThrow(new PermissionDeniedException()).when(guard).require(eq(actorId), eq(companyId), anyString());

        assertThrows(PermissionDeniedException.class, () -> updatePricing.execute(actorId, command("PEN", 8)));

        verifyNoInteractions(companyRepository, parkingRepository);
    }

    @Test
    void rejectsAnInactiveCompany() {
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.SUSPENDED)));

        assertThrows(CompanyNotActiveException.class, () -> updatePricing.execute(actorId, command("PEN", 8)));

        verify(parkingRepository, never()).save(any());
    }

    @Test
    void aParkingOfAnotherCompanyIsNotFound() {
        UUID otherParkingId = UUID.randomUUID();

        assertThrows(ParkingNotFoundException.class, () -> updatePricing.execute(actorId,
                new UpdateParkingPricingCommand(companyId, otherParkingId, "PEN", null, null, null)));
    }

    @Test
    void invalidPricingIsRejectedWithoutSaving() {
        assertThrows(InvalidInputException.class, () -> updatePricing.execute(actorId, command("PEN", 20)));
        assertThrows(InvalidInputException.class, () -> updatePricing.execute(actorId, command("ZZZ", 8)));

        verify(parkingRepository, never()).save(any());
    }

    /** Paquete nocturno de 5 desde las 20:00 hasta {@code endHour}. */
    private UpdateParkingPricingCommand command(String currency, int endHour) {
        return new UpdateParkingPricingCommand(
                companyId, parkingId, currency, new BigDecimal("5"), LocalTime.of(20, 0), LocalTime.of(endHour, 0));
    }
}
