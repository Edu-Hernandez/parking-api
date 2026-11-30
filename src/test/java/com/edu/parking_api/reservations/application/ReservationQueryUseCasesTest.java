package com.edu.parking_api.reservations.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.exception.CompanyNotFoundException;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.exception.ReservationNotFoundException;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.reservations.domain.pricing.PricingTerms;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.ReservationFilter;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Detalle e historial de reservas, por su dueño y por la empresa. */
class ReservationQueryUseCasesTest {

    private static final Instant START = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant END = Instant.parse("2026-06-01T16:00:00Z");

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID spaceId = UUID.randomUUID();
    private final UUID customerId = UUID.randomUUID();

    private CompanyPermissionGuard guard;
    private CompanyRepository companyRepository;
    private ParkingRepository parkingRepository;
    private ParkingSpaceRepository spaceRepository;
    private CustomerRepository customerRepository;
    private ReservationRepository reservationRepository;

    private GetMyReservationUseCase getMine;
    private ListMyReservationsUseCase listMine;
    private GetCompanyReservationUseCase getCompany;
    private ListCompanyReservationsUseCase listCompany;

    private Reservation userReservation;
    private Reservation counterReservation;

    @BeforeEach
    void setUp() {
        guard = mock(CompanyPermissionGuard.class);
        companyRepository = mock(CompanyRepository.class);
        parkingRepository = mock(ParkingRepository.class);
        spaceRepository = mock(ParkingSpaceRepository.class);
        customerRepository = mock(CustomerRepository.class);
        reservationRepository = mock(ReservationRepository.class);

        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        when(parkingRepository.findByIdAndCompanyId(parkingId, companyId))
                .thenReturn(Optional.of(Fixtures.parking(parkingId, companyId, "Sede Central", ParkingStatus.ACTIVE)));
        when(parkingRepository.findAllById(any()))
                .thenReturn(List.of(Fixtures.parking(parkingId, companyId, "Sede Central", ParkingStatus.ACTIVE)));
        when(spaceRepository.findAllById(any()))
                .thenReturn(List.of(Fixtures.space(spaceId, parkingId, "A1", SpaceStatus.AVAILABLE)));
        when(customerRepository.findAllByIdAndCompanyId(any(), eq(companyId))).thenReturn(List.of(
                Customer.reconstitute(customerId, companyId, DocumentType.DNI, "45123678", "Ana", "Pérez",
                        "999888777", null, Instant.now(), Instant.now())));

        userReservation = Reservation.bookForUser(actorId, spaceId, vehicle(actorId, null), quote());
        counterReservation = Reservation.bookAtCounter(customerId, spaceId, vehicle(null, customerId), quote(), false, START);

        ReservationDetailsAssembler assembler =
                new ReservationDetailsAssembler(spaceRepository, parkingRepository, customerRepository);
        ReservationLookup lookup = new ReservationLookup(reservationRepository);
        CompanyLookup companyLookup = new CompanyLookup(companyRepository);
        getMine = new GetMyReservationUseCase(lookup, assembler);
        listMine = new ListMyReservationsUseCase(reservationRepository, assembler);
        getCompany = new GetCompanyReservationUseCase(guard, companyLookup, lookup, assembler);
        listCompany = new ListCompanyReservationsUseCase(
                guard, companyLookup, new ParkingLookup(parkingRepository), reservationRepository, assembler);
    }

    // ---- Dueño ----

    @Test
    void anOwnerSeesItsReservationWithItsPlaceAndNoCustomer() {
        UUID id = UUID.randomUUID();
        when(reservationRepository.findByIdAndUserId(id, actorId)).thenReturn(Optional.of(userReservation));

        ReservationDetails details = getMine.execute(actorId, id);

        assertSame(userReservation, details.reservation());
        assertNull(details.customer());
        assertEquals(parkingId, details.place().parkingId());
        assertEquals("Sede Central", details.place().parkingName());
        assertEquals(spaceId, details.place().spaceId());
        assertEquals("A1", details.place().spaceCode());
    }

    @Test
    void anotherUsersReservationIsNotFound() {
        assertThrows(ReservationNotFoundException.class, () -> getMine.execute(actorId, UUID.randomUUID()));
    }

    @Test
    void theOwnerHistoryIsPagedFilteredAndClamped() {
        ReservationFilter filter = new ReservationFilter(ReservationStatus.CONFIRMED, parkingId, START, END);
        when(reservationRepository.findByUserId(actorId, filter, 0, 100))
                .thenReturn(new PageResult<>(List.of(userReservation), 0, 100, 1));

        PageResult<ReservationDetails> page = listMine.execute(actorId, filter, -5, 9999);

        assertEquals(1, page.totalItems());
        assertEquals(0, page.page());
        assertEquals(100, page.size());
        assertEquals("Sede Central", page.items().getFirst().place().parkingName());
        // Un usuario no recibe datos de clientes de mostrador, ni se consultan.
        verifyNoInteractions(customerRepository);
    }

    @Test
    void anEmptyHistoryDoesNotQueryThePlaces() {
        when(reservationRepository.findByUserId(any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageResult<>(List.of(), 0, 20, 0));

        PageResult<ReservationDetails> page = listMine.execute(actorId, ReservationFilter.none(), 0, 20);

        assertTrue(page.items().isEmpty());
        verifyNoInteractions(spaceRepository, parkingRepository);
    }

    @Test
    void aDateRangeMustBeOrdered() {
        assertThrows(InvalidInputException.class, () -> new ReservationFilter(null, null, END, START));
        assertThrows(InvalidInputException.class, () -> new ReservationFilter(null, null, START, START));
        assertDoesNotThrow(() -> new ReservationFilter(null, null, START, null));
    }

    // ---- Empresa ----

    @Test
    void theCompanySeesTheCounterCustomerButNotThePersonalDataOfPlatformUsers() {
        UUID counterId = UUID.randomUUID();
        UUID userReservationId = UUID.randomUUID();
        when(reservationRepository.findByIdAndCompanyId(counterId, companyId)).thenReturn(Optional.of(counterReservation));
        when(reservationRepository.findByIdAndCompanyId(userReservationId, companyId)).thenReturn(Optional.of(userReservation));

        ReservationDetails counter = getCompany.execute(actorId, companyId, counterId);
        ReservationDetails user = getCompany.execute(actorId, companyId, userReservationId);

        verify(guard, times(2)).require(actorId, companyId, ReservationPermissions.VIEW);
        assertEquals("Ana", counter.customer().getFirstName());
        assertEquals("45123678", counter.customer().getDocumentNumber());
        assertNull(user.customer());
    }

    @Test
    void aReservationOfAnotherCompanyIsNotFound() {
        assertThrows(ReservationNotFoundException.class, () -> getCompany.execute(actorId, companyId, UUID.randomUUID()));
    }

    @Test
    void theCompanyListIsPagedWithCustomersLoadedInOneBatch() {
        ReservationFilter filter = new ReservationFilter(ReservationStatus.CONFIRMED, parkingId, null, null);
        when(reservationRepository.findByCompanyId(companyId, filter, 2, 5))
                .thenReturn(new PageResult<>(List.of(counterReservation, userReservation), 2, 5, 12));

        PageResult<ReservationDetails> page = listCompany.execute(actorId, companyId, filter, 2, 5);

        verify(guard).require(actorId, companyId, ReservationPermissions.VIEW);
        assertEquals(12, page.totalItems());
        assertEquals(3, page.totalPages());
        assertEquals("Ana", page.items().get(0).customer().getFirstName());
        assertNull(page.items().get(1).customer());
        verify(customerRepository, times(1)).findAllByIdAndCompanyId(any(), eq(companyId));
        verify(spaceRepository, times(1)).findAllById(any());
    }

    @Test
    void filteringByAParkingOfAnotherCompanyIsNotFound() {
        ReservationFilter filter = new ReservationFilter(null, UUID.randomUUID(), null, null);

        assertThrows(ParkingNotFoundException.class, () -> listCompany.execute(actorId, companyId, filter, 0, 20));

        verify(reservationRepository, never()).findByCompanyId(any(), any(), anyInt(), anyInt());
    }

    @Test
    void companyQueriesNeedViewPermissionAndAnExistingCompany() {
        doThrow(new PermissionDeniedException()).when(guard).require(eq(actorId), eq(companyId), anyString());

        assertThrows(PermissionDeniedException.class,
                () -> listCompany.execute(actorId, companyId, ReservationFilter.none(), 0, 20));
        assertThrows(PermissionDeniedException.class, () -> getCompany.execute(actorId, companyId, UUID.randomUUID()));
        verifyNoInteractions(reservationRepository);

        UUID unknownCompany = UUID.randomUUID();
        assertThrows(CompanyNotFoundException.class,
                () -> listCompany.execute(actorId, unknownCompany, ReservationFilter.none(), 0, 20));
    }

    @Test
    void theAssemblerLoadsSpacesAndParkingsOnceForManyReservations() {
        ReservationDetailsAssembler assembler =
                new ReservationDetailsAssembler(spaceRepository, parkingRepository, customerRepository);

        List<ReservationDetails> details =
                assembler.forCompany(List.of(userReservation, counterReservation, userReservation), companyId);

        assertEquals(3, details.size());
        verify(spaceRepository, times(1)).findAllById(Set.of(spaceId));
        verify(parkingRepository, times(1)).findAllById(Set.of(parkingId));
        verify(customerRepository, times(1)).findAllByIdAndCompanyId(Set.of(customerId), companyId);
        assertTrue(assembler.forCompany(List.of(), companyId).isEmpty());
    }

    // ---- Auxiliares ----

    private Vehicle vehicle(UUID userId, UUID customerId) {
        return Vehicle.reconstitute(UUID.randomUUID(), userId, customerId, customerId == null ? null : companyId,
                "ABC123", VehicleType.CAR, null, null, null, Instant.now());
    }

    private static ReservationQuote quote() {
        PricingTerms terms = new PricingTerms(ReservationType.HOURLY, new BigDecimal("5.00"), null, null,
                ZoneId.of("America/Lima"));
        return new ReservationQuote(ReservationType.HOURLY, START, END, terms, "PEN", new BigDecimal("10.00"));
    }
}
