package com.edu.parking_api.reservations.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.exception.CompanyNotActiveException;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.customers.application.CustomerLookup;
import com.edu.parking_api.customers.application.CustomerOnboarding;
import com.edu.parking_api.customers.application.dto.CustomerData;
import com.edu.parking_api.customers.domain.exception.CustomerNotFoundException;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.reservations.application.dto.CounterReservationCommand;
import com.edu.parking_api.reservations.application.dto.CreateReservationCommand;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.exception.SpaceNotAvailableException;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.model.PaymentStatus;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.reservations.domain.pricing.PricingTerms;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import com.edu.parking_api.spaces.domain.exception.ParkingSpaceNotFoundException;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.vehicles.application.CustomerVehicleRegistry;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.domain.exception.VehicleNotFoundException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Reserva de autoservicio y de mostrador: reglas de orquestación con los puertos simulados. */
class CreateReservationUseCasesTest {

    private static final Instant NOW = Instant.parse("2026-06-01T13:00:00Z");
    private static final Instant START = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant END = Instant.parse("2026-06-01T16:00:00Z");

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID spaceId = UUID.randomUUID();
    private final UUID customerId = UUID.randomUUID();
    private final UUID customerVehicleId = UUID.randomUUID();
    private final UUID userVehicleId = UUID.randomUUID();

    private CompanyPermissionGuard guard;
    private CompanyRepository companyRepository;
    private CustomerRepository customerRepository;
    private VehicleRepository vehicleRepository;
    private ReservationQuoter quoter;
    private ReservationRepository reservationRepository;

    private CreateReservationUseCase selfService;
    private CreateCounterReservationUseCase counter;

    @BeforeEach
    void setUp() {
        guard = mock(CompanyPermissionGuard.class);
        companyRepository = mock(CompanyRepository.class);
        customerRepository = mock(CustomerRepository.class);
        vehicleRepository = mock(VehicleRepository.class);
        quoter = mock(ReservationQuoter.class);
        reservationRepository = mock(ReservationRepository.class);
        ParkingRepository parkingRepository = mock(ParkingRepository.class);
        ParkingSpaceRepository spaceRepository = mock(ParkingSpaceRepository.class);

        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        when(parkingRepository.findById(parkingId))
                .thenReturn(Optional.of(Fixtures.parking(parkingId, companyId, "Sede", ParkingStatus.ACTIVE)));
        when(parkingRepository.findByIdAndCompanyId(parkingId, companyId))
                .thenReturn(Optional.of(Fixtures.parking(parkingId, companyId, "Sede", ParkingStatus.ACTIVE)));
        when(spaceRepository.findByIdAndParkingId(spaceId, parkingId))
                .thenReturn(Optional.of(Fixtures.space(spaceId, parkingId, "A1", SpaceStatus.AVAILABLE)));

        when(customerRepository.findByIdAndCompanyId(customerId, companyId)).thenReturn(Optional.of(customer(customerId)));
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer saved = invocation.getArgument(0);
            return Customer.reconstitute(UUID.randomUUID(), saved.getCompanyId(), saved.getDocumentType(),
                    saved.getDocumentNumber(), saved.getFirstName(), saved.getLastName(), saved.getPhone(),
                    saved.getEmail(), Instant.now(), Instant.now());
        });
        when(vehicleRepository.findByIdAndCustomerId(customerVehicleId, customerId))
                .thenReturn(Optional.of(customerVehicle()));
        when(vehicleRepository.findByIdAndUserId(userVehicleId, actorId)).thenReturn(Optional.of(userVehicle()));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> {
            Vehicle saved = invocation.getArgument(0);
            return Vehicle.reconstitute(UUID.randomUUID(), null, saved.getCustomerId(), saved.getCompanyId(),
                    saved.getLicensePlate(), saved.getVehicleType(), null, null, null, Instant.now());
        });
        when(quoter.quote(any(), any(), any(), any(), any(), any())).thenAnswer(invocation ->
                quote(invocation.getArgument(4), invocation.getArgument(5)));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompanyLookup companyLookup = new CompanyLookup(companyRepository);
        ParkingLookup parkingLookup = new ParkingLookup(parkingRepository);
        selfService = new CreateReservationUseCase(
                parkingLookup, companyLookup, spaceRepository, vehicleRepository, quoter, reservationRepository);
        counter = new CreateCounterReservationUseCase(guard, companyLookup, parkingLookup, spaceRepository,
                new CustomerLookup(customerRepository), new CustomerOnboarding(customerRepository),
                new CustomerVehicleRegistry(vehicleRepository), quoter, reservationRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    // ---- Autoservicio ----

    @Test
    void selfServiceReservationIsConfirmedForTheAuthenticatedUser() {
        Reservation reservation = selfService.execute(actorId, selfServiceCommand(userVehicleId)).reservation();

        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        assertTrue(reservation.isOwnedBy(actorId));
        assertEquals(spaceId, reservation.getParkingSpaceId());
        assertEquals(userVehicleId, reservation.getVehicleId());
        assertEquals(new BigDecimal("10.00"), reservation.getTotalAmount());
        verify(quoter).quote(any(), any(), eq(VehicleType.CAR), eq(ReservationType.HOURLY), eq(START), eq(END));
        verify(reservationRepository).save(reservation);
    }

    @Test
    void selfServiceRejectsAVehicleThatIsNotTheUsers() {
        assertThrows(VehicleNotFoundException.class,
                () -> selfService.execute(UUID.randomUUID(), selfServiceCommand(userVehicleId)));
        assertThrows(VehicleNotFoundException.class, () -> selfService.execute(actorId, selfServiceCommand(customerVehicleId)));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void selfServiceHidesUnknownOrForeignParkingsAndSpaces() {
        assertThrows(ParkingNotFoundException.class, () -> selfService.execute(actorId,
                new CreateReservationCommand(UUID.randomUUID(), spaceId, userVehicleId, ReservationType.HOURLY, START, END)));
        assertThrows(ParkingSpaceNotFoundException.class, () -> selfService.execute(actorId,
                new CreateReservationCommand(parkingId, UUID.randomUUID(), userVehicleId, ReservationType.HOURLY, START, END)));
    }

    @Test
    void selfServiceTreatsAParkingOfAnInactiveCompanyAsNonexistent() {
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.SUSPENDED)));

        assertThrows(ParkingNotFoundException.class, () -> selfService.execute(actorId, selfServiceCommand(userVehicleId)));
    }

    @Test
    void selfServicePropagatesAnOccupiedSpace() {
        when(quoter.quote(any(), any(), any(), any(), any(), any())).thenThrow(new SpaceNotAvailableException());

        assertThrows(SpaceNotAvailableException.class, () -> selfService.execute(actorId, selfServiceCommand(userVehicleId)));

        verify(reservationRepository, never()).save(any());
    }

    // ---- Mostrador ----

    @Test
    void counterReservationForAnExistingCustomerAndVehicleIsConfirmed() {
        ReservationDetails details = counter.execute(actorId, counterCommand(
                false, START, customerId, null, customerVehicleId, null, null));

        verify(guard).require(actorId, companyId, ReservationPermissions.CREATE);
        verify(guard, never()).require(actorId, companyId, ReservationPermissions.REGISTER_PAYMENT);
        assertEquals(ReservationStatus.CONFIRMED, details.reservation().getStatus());
        assertEquals(customerId, details.reservation().getCustomerId());
        assertNull(details.reservation().getUserId());
        assertEquals(customerId, details.customer().getId());
        verify(customerRepository, never()).save(any());
        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void counterReservationRegistersTheNewCustomerAndVehicleAndEntersImmediately() {
        ReservationDetails details = counter.execute(actorId, counterCommand(
                true, null, null, newCustomer("45123678"), null, newVehicle("abc-123"), null));

        Reservation reservation = details.reservation();
        assertEquals(ReservationStatus.IN_PROGRESS, reservation.getStatus());
        assertEquals(NOW, reservation.getStartAt());
        assertEquals(NOW, reservation.getCheckedInAt());
        assertEquals("ABC123", reservation.getLicensePlate());
        assertNotNull(details.customer().getId());
        assertEquals(details.customer().getId(), reservation.getCustomerId());
        verify(customerRepository).save(any(Customer.class));
        verify(vehicleRepository).save(any(Vehicle.class));
        verify(quoter).quote(any(), any(), eq(VehicleType.CAR), eq(ReservationType.HOURLY), eq(NOW), eq(END));
    }

    @Test
    void anExistingCustomerCanBringANewVehicle() {
        ReservationDetails details = counter.execute(actorId, counterCommand(
                false, START, customerId, null, null, newVehicle("XYZ987"), null));

        assertEquals("XYZ987", details.reservation().getLicensePlate());
        assertEquals(customerId, details.reservation().getCustomerId());
        verify(customerRepository, never()).save(any());
        verify(vehicleRepository).save(any(Vehicle.class));
    }

    @Test
    void withoutAnAmountThePaymentCoversTheWholeTotal() {
        ReservationDetails details = counter.execute(actorId, counterCommand(
                false, START, customerId, null, customerVehicleId, null,
                new CounterReservationCommand.Payment(null, PaymentMethod.CASH)));

        verify(guard).require(actorId, companyId, ReservationPermissions.REGISTER_PAYMENT);
        assertEquals(PaymentStatus.PAID, details.reservation().paymentStatus());
        assertEquals(new BigDecimal("10.00"), details.reservation().getPaidAmount());
        assertEquals(PaymentMethod.CASH, details.reservation().getPaymentMethod());
        assertEquals(NOW, details.reservation().getPaidAt());
    }

    @Test
    void aPartialPaymentLeavesABalance() {
        ReservationDetails details = counter.execute(actorId, counterCommand(
                false, START, customerId, null, customerVehicleId, null,
                new CounterReservationCommand.Payment(new BigDecimal("4"), PaymentMethod.CARD)));

        assertEquals(PaymentStatus.PARTIAL, details.reservation().paymentStatus());
        assertEquals(new BigDecimal("6.00"), details.reservation().balanceDue());
    }

    @Test
    void chargingAtCreationRequiresThePaymentPermissionToo() {
        doThrow(new PermissionDeniedException()).when(guard)
                .require(actorId, companyId, ReservationPermissions.REGISTER_PAYMENT);

        assertThrows(PermissionDeniedException.class, () -> counter.execute(actorId, counterCommand(
                false, START, customerId, null, customerVehicleId, null,
                new CounterReservationCommand.Payment(null, PaymentMethod.CASH))));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void anActorWithoutPermissionTouchesNothing() {
        doThrow(new PermissionDeniedException()).when(guard).require(eq(actorId), eq(companyId), anyString());

        assertThrows(PermissionDeniedException.class, () -> counter.execute(actorId, counterCommand(
                false, START, customerId, null, customerVehicleId, null, null)));

        verifyNoInteractions(companyRepository, customerRepository, vehicleRepository, quoter, reservationRepository);
    }

    @Test
    void counterReservationsNeedAnActiveCompany() {
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.SUSPENDED)));

        assertThrows(CompanyNotActiveException.class, () -> counter.execute(actorId, counterCommand(
                false, START, customerId, null, customerVehicleId, null, null)));
    }

    @Test
    void aTakenSpaceStopsTheFlowBeforeAnythingIsWritten() {
        when(quoter.quote(any(), any(), any(), any(), any(), any())).thenThrow(new SpaceNotAvailableException());

        assertThrows(SpaceNotAvailableException.class, () -> counter.execute(actorId, counterCommand(
                false, START, null, newCustomer("45123678"), null, newVehicle("ABC123"), null)));

        verify(customerRepository, never()).save(any());
        verify(vehicleRepository, never()).save(any());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void aCustomerOrVehicleOfAnotherScopeIsNotFound() {
        assertThrows(CustomerNotFoundException.class, () -> counter.execute(actorId, counterCommand(
                false, START, UUID.randomUUID(), null, customerVehicleId, null, null)));
        assertThrows(VehicleNotFoundException.class, () -> counter.execute(actorId, counterCommand(
                false, START, customerId, null, UUID.randomUUID(), null, null)));
    }

    @Test
    void parkingAndSpaceMustBelongToTheCompanyInThePath() {
        assertThrows(ParkingNotFoundException.class, () -> counter.execute(actorId, new CounterReservationCommand(
                companyId, UUID.randomUUID(), spaceId, ReservationType.HOURLY, START, END, false,
                customerId, null, customerVehicleId, null, null)));
        assertThrows(ParkingSpaceNotFoundException.class, () -> counter.execute(actorId, new CounterReservationCommand(
                companyId, parkingId, UUID.randomUUID(), ReservationType.HOURLY, START, END, false,
                customerId, null, customerVehicleId, null, null)));
    }

    @Test
    void impossibleCombinationsAreRejectedBeforeTouchingTheDatabase() {
        // Ni cliente existente ni nuevo, o los dos a la vez.
        assertInvalid(counterCommand(false, START, null, null, customerVehicleId, null, null));
        assertInvalid(counterCommand(false, START, customerId, newCustomer("45123678"), null, newVehicle("ABC123"), null));
        // Ni vehículo existente ni nuevo, o los dos a la vez.
        assertInvalid(counterCommand(false, START, customerId, null, null, null, null));
        assertInvalid(counterCommand(false, START, customerId, null, customerVehicleId, newVehicle("ABC123"), null));
        // Un cliente nuevo no puede traer un vehículo existente.
        assertInvalid(counterCommand(false, START, null, newCustomer("45123678"), customerVehicleId, null, null));
        // Con ingreso inmediato no se indica el inicio; sin él es obligatorio.
        assertInvalid(counterCommand(true, START, customerId, null, customerVehicleId, null, null));
        assertInvalid(counterCommand(false, null, customerId, null, customerVehicleId, null, null));

        verifyNoInteractions(customerRepository, vehicleRepository, quoter, reservationRepository);
    }

    // ---- Auxiliares ----

    private void assertInvalid(CounterReservationCommand command) {
        assertThrows(InvalidInputException.class, () -> counter.execute(actorId, command));
    }

    private CreateReservationCommand selfServiceCommand(UUID vehicleId) {
        return new CreateReservationCommand(parkingId, spaceId, vehicleId, ReservationType.HOURLY, START, END);
    }

    private CounterReservationCommand counterCommand(
            boolean checkInNow,
            Instant startAt,
            UUID existingCustomer,
            CustomerData newCustomer,
            UUID existingVehicle,
            RegisterVehicleCommand newVehicle,
            CounterReservationCommand.Payment payment) {
        return new CounterReservationCommand(companyId, parkingId, spaceId, ReservationType.HOURLY, startAt, END,
                checkInNow, existingCustomer, newCustomer, existingVehicle, newVehicle, payment);
    }

    private Customer customer(UUID id) {
        return Customer.reconstitute(id, companyId, DocumentType.DNI, "11111111", "Ana", "Pérez", "999888777",
                null, Instant.now(), Instant.now());
    }

    private Vehicle customerVehicle() {
        return Vehicle.reconstitute(customerVehicleId, null, customerId, companyId, "ABC123", VehicleType.CAR,
                null, null, null, Instant.now());
    }

    private Vehicle userVehicle() {
        return Vehicle.reconstitute(userVehicleId, actorId, null, null, "USR123", VehicleType.CAR,
                null, null, null, Instant.now());
    }

    private static CustomerData newCustomer(String document) {
        return new CustomerData(DocumentType.DNI, document, "Luis", "Rojas", "988777666", null);
    }

    private static RegisterVehicleCommand newVehicle(String plate) {
        return new RegisterVehicleCommand(plate, VehicleType.CAR, null, null, null);
    }

    private static ReservationQuote quote(Instant start, Instant end) {
        PricingTerms terms = new PricingTerms(ReservationType.HOURLY, new BigDecimal("5.00"), null, null,
                ZoneId.of("America/Lima"));
        return new ReservationQuote(ReservationType.HOURLY, start, end, terms, "PEN", new BigDecimal("10.00"));
    }
}
