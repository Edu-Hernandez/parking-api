package com.edu.parking_api.reservations.presentation.dto;

import com.edu.parking_api.customers.presentation.dto.CustomerRequest;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.vehicles.presentation.dto.VehicleRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Reserva de mostrador. La empresa sale de la ruta. Qué combinaciones de cliente, vehículo y horario son
 * válidas lo resuelve el caso de uso (ver {@code CounterReservationCommand}).
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo
 * omite, por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class CounterReservationRequest {

    @NotNull(message = "El estacionamiento es obligatorio")
    private UUID parkingId;

    @NotNull(message = "La plaza es obligatoria")
    private UUID spaceId;

    @NotNull(message = "El tipo de reserva es obligatorio")
    private ReservationType reservationType;

    private OffsetDateTime startAt;

    @NotNull(message = "El fin de la reserva es obligatorio")
    private OffsetDateTime endAt;

    private boolean checkInNow;

    private UUID customerId;

    @Valid
    private CustomerRequest newCustomer;

    private UUID vehicleId;

    @Valid
    private VehicleRequest newVehicle;

    @Valid
    private PaymentRequest payment;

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

    public boolean isCheckInNow() {
        return checkInNow;
    }

    public void setCheckInNow(boolean checkInNow) {
        this.checkInNow = checkInNow;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public CustomerRequest getNewCustomer() {
        return newCustomer;
    }

    public void setNewCustomer(CustomerRequest newCustomer) {
        this.newCustomer = newCustomer;
    }

    public UUID getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(UUID vehicleId) {
        this.vehicleId = vehicleId;
    }

    public VehicleRequest getNewVehicle() {
        return newVehicle;
    }

    public void setNewVehicle(VehicleRequest newVehicle) {
        this.newVehicle = newVehicle;
    }

    public PaymentRequest getPayment() {
        return payment;
    }

    public void setPayment(PaymentRequest payment) {
        this.payment = payment;
    }
}
