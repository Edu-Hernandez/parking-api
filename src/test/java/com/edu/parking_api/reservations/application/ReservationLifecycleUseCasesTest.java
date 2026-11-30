package com.edu.parking_api.reservations.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.exception.CompanyNotActiveException;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.domain.exception.InvalidReservationStateException;
import com.edu.parking_api.reservations.domain.exception.PaymentExceedsBalanceException;
import com.edu.parking_api.reservations.domain.exception.ReservationNotFoundException;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.model.PaymentStatus;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.reservations.domain.pricing.PricingTerms;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Cancelación, ingreso, salida, no presentado y pago. La reserva base es de 09:00 a 11:00 en Lima (14:00Z a
 * 16:00Z) a 5 por hora, total 10. Cada prueba fija la hora actual con {@link #at(Instant)}.
 */
class ReservationLifecycleUseCasesTest {

    private static final Instant START = Instant.parse("2026-06-01T14:00:00Z");
    private static final Instant END = Instant.parse("2026-06-01T16:00:00Z");

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID parkingId = UUID.randomUUID();
    private final UUID spaceId = UUID.randomUUID();
    private final UUID customerId = UUID.randomUUID();

    private CompanyPermissionGuard guard;
    private CompanyRepository companyRepository;
    private ReservationRepository reservationRepository;
    private ReservationDetailsAssembler assembler;

    private Reservation counterReservation;
    private Reservation userReservation;

    @BeforeEach
    void setUp() {
        guard = mock(CompanyPermissionGuard.class);
        companyRepository = mock(CompanyRepository.class);
        reservationRepository = mock(ReservationRepository.class);
        ParkingRepository parkingRepository = mock(ParkingRepository.class);
        ParkingSpaceRepository spaceRepository = mock(ParkingSpaceRepository.class);
        CustomerRepository customerRepository = mock(CustomerRepository.class);

        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        when(spaceRepository.findAllById(any()))
                .thenReturn(List.of(Fixtures.space(spaceId, parkingId, "A1", SpaceStatus.AVAILABLE)));
        when(parkingRepository.findAllById(any()))
                .thenReturn(List.of(Fixtures.parking(parkingId, companyId, "Sede Central", ParkingStatus.ACTIVE)));
        when(customerRepository.findAllByIdAndCompanyId(any(), eq(companyId))).thenReturn(List.of(
                Customer.reconstitute(customerId, companyId, DocumentType.DNI, "45123678", "Ana", "Pérez",
                        "999888777", null, Instant.now(), Instant.now())));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assembler = new ReservationDetailsAssembler(spaceRepository, parkingRepository, customerRepository);

        counterReservation = Reservation.bookAtCounter(customerId, spaceId, vehicle(null, customerId), quote(), false, START);
        userReservation = Reservation.bookForUser(actorId, spaceId, vehicle(actorId, null), quote());
        when(reservationRepository.findByIdAndCompanyId(any(), eq(companyId))).thenReturn(Optional.empty());
        when(reservationRepository.findByIdAndCompanyId(counterId(), companyId)).thenReturn(Optional.of(counterReservation));
        when(reservationRepository.findByIdAndUserId(any(), any())).thenReturn(Optional.empty());
        when(reservationRepository.findByIdAndUserId(userId(), actorId)).thenReturn(Optional.of(userReservation));
    }

    // ---- Cancelación ----

    @Test
    void theOwnerCancelsBeforeTheStart() {
        ReservationDetails details = at(START.minusSeconds(60)).cancelMine.execute(actorId, userId());

        assertEquals(ReservationStatus.CANCELLED, details.reservation().getStatus());
        assertNull(details.customer());
        assertEquals("Sede Central", details.place().parkingName());
        assertEquals("A1", details.place().spaceCode());
        verify(reservationRepository).save(userReservation);
    }

    @Test
    void theOwnerCannotCancelOnceItStartedNorSomeoneElsesReservation() {
        assertThrows(InvalidReservationStateException.class, () -> at(START).cancelMine.execute(actorId, userId()));
        assertThrows(ReservationNotFoundException.class,
                () -> at(START.minusSeconds(60)).cancelMine.execute(UUID.randomUUID(), userId()));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void anOperatorCancelsUnderTheCancelPermissionEvenAfterTheStart() {
        ReservationDetails details = at(START.plusSeconds(1800)).cancelCompany.execute(actorId, companyId, counterId());

        verify(guard).require(actorId, companyId, ReservationPermissions.CANCEL);
        assertEquals(ReservationStatus.CANCELLED, details.reservation().getStatus());
        assertEquals("Ana", details.customer().getFirstName());
    }

    // ---- Ingreso, salida y no presentado ----

    @Test
    void checkInMovesAConfirmedReservationToInProgress() {
        Instant arrival = START.plusSeconds(300);

        ReservationDetails details = at(arrival).checkIn.execute(actorId, companyId, counterId());

        verify(guard).require(actorId, companyId, ReservationPermissions.CHECK_IN_OUT);
        assertEquals(ReservationStatus.IN_PROGRESS, details.reservation().getStatus());
        assertEquals(arrival, details.reservation().getCheckedInAt());
    }

    @Test
    void checkInBeforeTheStartIsRejectedAndNothingIsSaved() {
        assertThrows(InvalidReservationStateException.class,
                () -> at(START.minusSeconds(1)).checkIn.execute(actorId, companyId, counterId()));

        verify(reservationRepository, never()).save(any());
    }

    @Test
    void checkOutAfterTheEndRecalculatesTheTotalAndLeavesABalance() {
        counterReservation.registerPayment(new BigDecimal("10"), PaymentMethod.CASH, START);
        counterReservation.checkIn(START);

        // Sale a las 12:30 en Lima: 3,5 horas, se cobran 4.
        ReservationDetails details = at(START.plusSeconds(3 * 3600 + 1800)).checkOut.execute(actorId, companyId, counterId());

        verify(guard).require(actorId, companyId, ReservationPermissions.CHECK_IN_OUT);
        Reservation reservation = details.reservation();
        assertEquals(ReservationStatus.COMPLETED, reservation.getStatus());
        assertEquals(new BigDecimal("20.00"), reservation.getTotalAmount());
        assertEquals(PaymentStatus.PARTIAL, reservation.paymentStatus());
        assertEquals(new BigDecimal("10.00"), reservation.balanceDue());
    }

    @Test
    void checkOutRequiresAReservationInProgress() {
        assertThrows(InvalidReservationStateException.class,
                () -> at(END).checkOut.execute(actorId, companyId, counterId()));
    }

    @Test
    void noShowIsOnlyPossibleAfterTheStart() {
        assertThrows(InvalidReservationStateException.class,
                () -> at(START.minusSeconds(1)).noShow.execute(actorId, companyId, counterId()));

        ReservationDetails details = at(START.plusSeconds(1)).noShow.execute(actorId, companyId, counterId());

        verify(guard, atLeastOnce()).require(actorId, companyId, ReservationPermissions.CHECK_IN_OUT);
        assertEquals(ReservationStatus.NO_SHOW, details.reservation().getStatus());
    }

    // ---- Pago ----

    @Test
    void paymentsAccumulateAndCannotExceedTheBalance() {
        Ctx ctx = at(START);

        ReservationDetails partial = ctx.pay.execute(actorId, companyId, counterId(), new BigDecimal("4"), PaymentMethod.CASH);
        verify(guard).require(actorId, companyId, ReservationPermissions.REGISTER_PAYMENT);
        assertEquals(PaymentStatus.PARTIAL, partial.reservation().paymentStatus());

        assertThrows(PaymentExceedsBalanceException.class,
                () -> ctx.pay.execute(actorId, companyId, counterId(), new BigDecimal("7"), PaymentMethod.CARD));

        ReservationDetails full = ctx.pay.execute(actorId, companyId, counterId(), new BigDecimal("6"), PaymentMethod.CARD);
        assertEquals(PaymentStatus.PAID, full.reservation().paymentStatus());
        assertEquals(new BigDecimal("10.00"), full.reservation().getPaidAmount());
        assertEquals(PaymentMethod.CARD, full.reservation().getPaymentMethod());
        assertEquals(START, full.reservation().getPaidAt());
    }

    // ---- Ámbito, permisos y empresa ----

    @Test
    void aReservationOfAnotherCompanyIsNotFoundInEveryOperation() {
        UUID foreign = UUID.randomUUID();
        Ctx ctx = at(START);

        assertThrows(ReservationNotFoundException.class, () -> ctx.checkIn.execute(actorId, companyId, foreign));
        assertThrows(ReservationNotFoundException.class, () -> ctx.checkOut.execute(actorId, companyId, foreign));
        assertThrows(ReservationNotFoundException.class, () -> ctx.noShow.execute(actorId, companyId, foreign));
        assertThrows(ReservationNotFoundException.class, () -> ctx.cancelCompany.execute(actorId, companyId, foreign));
        assertThrows(ReservationNotFoundException.class,
                () -> ctx.pay.execute(actorId, companyId, foreign, BigDecimal.ONE, PaymentMethod.CASH));
    }

    @Test
    void withoutPermissionNothingIsTouched() {
        doThrow(new PermissionDeniedException()).when(guard).require(eq(actorId), eq(companyId), anyString());
        Ctx ctx = at(START);

        assertThrows(PermissionDeniedException.class, () -> ctx.checkIn.execute(actorId, companyId, counterId()));
        assertThrows(PermissionDeniedException.class, () -> ctx.checkOut.execute(actorId, companyId, counterId()));
        assertThrows(PermissionDeniedException.class, () -> ctx.noShow.execute(actorId, companyId, counterId()));
        assertThrows(PermissionDeniedException.class, () -> ctx.cancelCompany.execute(actorId, companyId, counterId()));
        assertThrows(PermissionDeniedException.class,
                () -> ctx.pay.execute(actorId, companyId, counterId(), BigDecimal.ONE, PaymentMethod.CASH));

        verifyNoInteractions(companyRepository, reservationRepository);
    }

    @Test
    void operationsNeedAnActiveCompany() {
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.SUSPENDED)));
        Ctx ctx = at(START);

        assertThrows(CompanyNotActiveException.class, () -> ctx.checkIn.execute(actorId, companyId, counterId()));
        assertThrows(CompanyNotActiveException.class, () -> ctx.checkOut.execute(actorId, companyId, counterId()));
        assertThrows(CompanyNotActiveException.class, () -> ctx.noShow.execute(actorId, companyId, counterId()));
        assertThrows(CompanyNotActiveException.class, () -> ctx.cancelCompany.execute(actorId, companyId, counterId()));
        assertThrows(CompanyNotActiveException.class,
                () -> ctx.pay.execute(actorId, companyId, counterId(), BigDecimal.ONE, PaymentMethod.CASH));
        verify(reservationRepository, never()).save(any());
    }

    // ---- Auxiliares ----

    /** Casos de uso con el reloj fijado en {@code now}. */
    private Ctx at(Instant now) {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        CompanyLookup companyLookup = new CompanyLookup(companyRepository);
        ReservationLookup lookup = new ReservationLookup(reservationRepository);
        return new Ctx(
                new CancelMyReservationUseCase(lookup, reservationRepository, assembler, clock),
                new CancelCompanyReservationUseCase(guard, companyLookup, lookup, reservationRepository, assembler),
                new CheckInReservationUseCase(guard, companyLookup, lookup, reservationRepository, assembler, clock),
                new CheckOutReservationUseCase(guard, companyLookup, lookup, reservationRepository, assembler, clock),
                new MarkNoShowUseCase(guard, companyLookup, lookup, reservationRepository, assembler, clock),
                new RegisterPaymentUseCase(guard, companyLookup, lookup, reservationRepository, assembler, clock));
    }

    private record Ctx(
            CancelMyReservationUseCase cancelMine,
            CancelCompanyReservationUseCase cancelCompany,
            CheckInReservationUseCase checkIn,
            CheckOutReservationUseCase checkOut,
            MarkNoShowUseCase noShow,
            RegisterPaymentUseCase pay) {}

    // Las reservas se crean sin id; estas pruebas las localizan por uno fijo que el repositorio simulado reconoce.
    private final UUID counterReservationId = UUID.randomUUID();
    private final UUID userReservationId = UUID.randomUUID();

    private UUID counterId() {
        return counterReservationId;
    }

    private UUID userId() {
        return userReservationId;
    }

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
