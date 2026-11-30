package com.edu.parking_api.reservations.presentation;

import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import com.edu.parking_api.auth.presentation.CurrentUser;
import com.edu.parking_api.common.PageResponse;
import com.edu.parking_api.reservations.application.CancelMyReservationUseCase;
import com.edu.parking_api.reservations.application.CreateReservationUseCase;
import com.edu.parking_api.reservations.application.GetMyReservationUseCase;
import com.edu.parking_api.reservations.application.ListMyReservationsUseCase;
import com.edu.parking_api.reservations.application.dto.CreateReservationCommand;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.repository.ReservationFilter;
import com.edu.parking_api.reservations.presentation.dto.CreateReservationRequest;
import com.edu.parking_api.reservations.presentation.dto.ReservationResponse;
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
 * Reservas del usuario autenticado (autoservicio). No hay permisos por empresa: cada usuario solo opera
 * sobre sus propias reservas, y una ajena responde 404 como si no existiera.
 */
@RestController
@RequestMapping("/reservations")
public class ReservationController {

    private final CreateReservationUseCase createReservationUseCase;
    private final GetMyReservationUseCase getMyReservationUseCase;
    private final ListMyReservationsUseCase listMyReservationsUseCase;
    private final CancelMyReservationUseCase cancelMyReservationUseCase;

    public ReservationController(
            CreateReservationUseCase createReservationUseCase,
            GetMyReservationUseCase getMyReservationUseCase,
            ListMyReservationsUseCase listMyReservationsUseCase,
            CancelMyReservationUseCase cancelMyReservationUseCase) {
        this.createReservationUseCase = createReservationUseCase;
        this.getMyReservationUseCase = getMyReservationUseCase;
        this.listMyReservationsUseCase = listMyReservationsUseCase;
        this.cancelMyReservationUseCase = cancelMyReservationUseCase;
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> create(
            @CurrentUser AuthenticatedUser actor,
            @Valid @RequestBody CreateReservationRequest request) {
        var details = createReservationUseCase.execute(actor.id(), new CreateReservationCommand(
                request.getParkingId(),
                request.getSpaceId(),
                request.getVehicleId(),
                request.getReservationType(),
                request.getStartAt().toInstant(),
                request.getEndAt().toInstant()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(ReservationResponse.from(details));
    }

    /** Historial propio, las que empiezan más tarde primero. {@code from}/{@code to} acotan por solape. */
    @GetMapping
    public ResponseEntity<PageResponse<ReservationResponse>> list(
            @CurrentUser AuthenticatedUser actor,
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
                listMyReservationsUseCase.execute(actor.id(), filter, page, size).map(ReservationResponse::from)));
    }

    @GetMapping("/{reservationId}")
    public ResponseEntity<ReservationResponse> get(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID reservationId) {
        return ResponseEntity.ok(ReservationResponse.from(getMyReservationUseCase.execute(actor.id(), reservationId)));
    }

    /** Solo antes de que empiece la reserva. */
    @PostMapping("/{reservationId}/cancel")
    public ResponseEntity<ReservationResponse> cancel(
            @CurrentUser AuthenticatedUser actor,
            @PathVariable UUID reservationId) {
        return ResponseEntity.ok(ReservationResponse.from(cancelMyReservationUseCase.execute(actor.id(), reservationId)));
    }
}
