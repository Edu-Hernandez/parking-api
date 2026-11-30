package com.edu.parking_api.reservations.presentation.dto;

import com.edu.parking_api.reservations.domain.model.ReservationType;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Reserva de autoservicio. No incluye el total ni el dueño: el servidor calcula el importe con las
 * tarifas vigentes y la reserva es siempre del usuario autenticado.
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo
 * omite, por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class CreateReservationRequest {

    @NotNull(message = "El estacionamiento es obligatorio")
    private UUID parkingId;

    @NotNull(message = "La plaza es obligatoria")
    private UUID spaceId;

    @NotNull(message = "El vehículo es obligatorio")
    private UUID vehicleId;

    @NotNull(message = "El tipo de reserva es obligatorio")
    private ReservationType reservationType;

    @NotNull(message = "El inicio de la reserva es obligatorio")
    private OffsetDateTime startAt;

    @NotNull(message = "El fin de la reserva es obligatorio")
    private OffsetDateTime endAt;

    public UUID getParkingId() {
        return parkingId;
    }

    public void setParkingId(UUID parkingId) {
        this.parkingId = parkingId;
    }

    public UUID getSpaceId() {
        return spaceId;
    }

    public void setSpaceId(UUID spaceId) {
        this.spaceId = spaceId;
    }

    public UUID getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(UUID vehicleId) {
        this.vehicleId = vehicleId;
    }

    public ReservationType getReservationType() {
        return reservationType;
    }

    public void setReservationType(ReservationType reservationType) {
        this.reservationType = reservationType;
    }

    public OffsetDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(OffsetDateTime startAt) {
        this.startAt = startAt;
    }

    public OffsetDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(OffsetDateTime endAt) {
        this.endAt = endAt;
    }
}
