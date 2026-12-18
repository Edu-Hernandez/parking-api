package com.edu.parking_api.reservations.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.common.PageResponse;
import com.edu.parking_api.customers.presentation.dto.CustomerRequest;
import com.edu.parking_api.reservations.application.CancelCompanyReservationUseCase;
import com.edu.parking_api.reservations.application.CheckInReservationUseCase;
import com.edu.parking_api.reservations.application.CheckOutReservationUseCase;
import com.edu.parking_api.reservations.application.CreateCounterReservationUseCase;
import com.edu.parking_api.reservations.application.GetCashSummaryUseCase;
import com.edu.parking_api.reservations.application.GetCompanyReservationUseCase;
import com.edu.parking_api.reservations.application.ListCompanyReservationsUseCase;
import com.edu.parking_api.reservations.application.MarkNoShowUseCase;
import com.edu.parking_api.reservations.application.RegisterPaymentUseCase;
import com.edu.parking_api.reservations.application.dto.CounterReservationCommand;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.repository.ReservationFilter;
import com.edu.parking_api.reservations.presentation.dto.CashSummaryResponse;
import com.edu.parking_api.reservations.presentation.dto.CounterReservationRequest;
import com.edu.parking_api.reservations.presentation.dto.PaymentRequest;
import com.edu.parking_api.reservations.presentation.dto.RegisterPaymentRequest;
import com.edu.parking_api.reservations.presentation.dto.ReservationResponse;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.presentation.dto.VehicleRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Operación de mostrador de una empresa sobre sus reservas. Permisos RESERVATIONS_*: ADMIN todos;
 * EMPLOYEE todos menos cancelar.
 */
@RestController
@RequestMapping("/companies/{companyId}/reservations")
public class CompanyReservationController {

    private final CreateCounterReservationUseCase createCounterReservationUseCase;
    private final ListCompanyReservationsUseCase listCompanyReservationsUseCase;
    private final GetCompanyReservationUseCase getCompanyReservationUseCase;
    private final CheckInReservationUseCase checkInReservationUseCase;
    private final CheckOutReservationUseCase checkOutReservationUseCase;
    private final MarkNoShowUseCase markNoShowUseCase;
    private final CancelCompanyReservationUseCase cancelCompanyReservationUseCase;
    private final RegisterPaymentUseCase registerPaymentUseCase;
    private final GetCashSummaryUseCase getCashSummaryUseCase;

    public CompanyReservationController(
            CreateCounterReservationUseCase createCounterReservationUseCase,
            ListCompanyReservationsUseCase listCompanyReservationsUseCase,
            GetCompanyReservationUseCase getCompanyReservationUseCase,
            CheckInReservationUseCase checkInReservationUseCase,
            CheckOutReservationUseCase checkOutReservationUseCase,
            MarkNoShowUseCase markNoShowUseCase,
            CancelCompanyReservationUseCase cancelCompanyReservationUseCase,
            RegisterPaymentUseCase registerPaymentUseCase,
            GetCashSummaryUseCase getCashSummaryUseCase) {
        this.createCounterReservationUseCase = createCounterReservationUseCase;
        this.listCompanyReservationsUseCase = listCompanyReservationsUseCase;
        this.getCompanyReservationUseCase = getCompanyReservationUseCase;
        this.checkInReservationUseCase = checkInReservationUseCase;
        this.checkOutReservationUseCase = checkOutReservationUseCase;
        this.markNoShowUseCase = markNoShowUseCase;
        this.cancelCompanyReservationUseCase = cancelCompanyReservationUseCase;
        this.registerPaymentUseCase = registerPaymentUseCase;
        this.getCashSummaryUseCase = getCashSummaryUseCase;
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> create(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @Valid @RequestBody CounterReservationRequest request) {
        CustomerRequest newCustomer = request.getNewCustomer();
        VehicleRequest newVehicle = request.getNewVehicle();
        PaymentRequest payment = request.getPayment();

        var details = createCounterReservationUseCase.execute(actor.id(), new CounterReservationCommand(
                companyId,
                request.getParkingId(),
                request.getSpaceId(),
                request.getReservationType(),
                request.getStartAt() == null ? null : request.getStartAt().toInstant(),
                request.getEndAt().toInstant(),
                request.isCheckInNow(),
                request.getCustomerId(),
                newCustomer == null ? null : newCustomer.toData(),
                request.getVehicleId(),
                newVehicle == null
                        ? null
                        : new RegisterVehicleCommand(
                                newVehicle.getLicensePlate(),
                                newVehicle.getVehicleType(),
                                newVehicle.getBrand(),
                                newVehicle.getModel(),
                                newVehicle.getColor()),
                payment == null ? null : new CounterReservationCommand.Payment(payment.getAmount(), payment.getMethod())
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(ReservationResponse.from(details));
    }

    /** Las que empiezan más tarde primero. {@code from}/{@code to} acotan por solape con la reserva. */
    @GetMapping
    public ResponseEntity<PageResponse<ReservationResponse>> list(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(required = false) UUID parkingId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ReservationFilter filter = new ReservationFilter(
                status,
                parkingId,
                from == null ? null : from.toInstant(),
                to == null ? null : to.toInstant());
        return ResponseEntity.ok(PageResponse.from(
                listCompanyReservationsUseCase.execute(actor.id(), companyId, filter, page, size)
                        .map(ReservationResponse::from)));
    }

    @GetMapping("/cash-summary")
    public ResponseEntity<CashSummaryResponse> cashSummary(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) UUID parkingId) {
        var summary = getCashSummaryUseCase.execute(
                actor.id(),
                companyId,
                parkingId,
                from.toInstant(),
                to.toInstant()
        );
        return ResponseEntity.ok(CashSummaryResponse.from(summary));
    }

    @GetMapping("/{reservationId}")
    public ResponseEntity<ReservationResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID reservationId) {
        return ResponseEntity.ok(ReservationResponse.from(
                getCompanyReservationUseCase.execute(actor.id(), companyId, reservationId)));
    }

    @PostMapping("/{reservationId}/check-in")
    public ResponseEntity<ReservationResponse> checkIn(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID reservationId) {
        return ResponseEntity.ok(ReservationResponse.from(
                checkInReservationUseCase.execute(actor.id(), companyId, reservationId)));
    }

    @PostMapping("/{reservationId}/check-out")
    public ResponseEntity<ReservationResponse> checkOut(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID reservationId) {
        return ResponseEntity.ok(ReservationResponse.from(
                checkOutReservationUseCase.execute(actor.id(), companyId, reservationId)));
    }

    @PostMapping("/{reservationId}/no-show")
    public ResponseEntity<ReservationResponse> noShow(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID reservationId) {
        return ResponseEntity.ok(ReservationResponse.from(
                markNoShowUseCase.execute(actor.id(), companyId, reservationId)));
    }

    @PostMapping("/{reservationId}/cancel")
    public ResponseEntity<ReservationResponse> cancel(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID reservationId) {
        return ResponseEntity.ok(ReservationResponse.from(
                cancelCompanyReservationUseCase.execute(actor.id(), companyId, reservationId)));
    }

    @PostMapping("/{reservationId}/payments")
    public ResponseEntity<ReservationResponse> registerPayment(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID companyId,
            @PathVariable UUID reservationId,
            @Valid @RequestBody RegisterPaymentRequest request) {
        return ResponseEntity.ok(ReservationResponse.from(registerPaymentUseCase.execute(
                actor.id(), companyId, reservationId, request.getAmount(), request.getMethod())));
    }
}
