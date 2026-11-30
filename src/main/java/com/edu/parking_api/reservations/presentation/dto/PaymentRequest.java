package com.edu.parking_api.reservations.presentation.dto;

import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Cobro enviado junto con una reserva de mostrador. Sin {@code amount} se cobra el total de la reserva.
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo
 * omite, por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class PaymentRequest {

    @Positive(message = "El monto debe ser mayor que cero")
    @Digits(integer = 8, fraction = 2, message = "El monto admite hasta 8 enteros y 2 decimales")
    private BigDecimal amount;

    @NotNull(message = "El medio de pago es obligatorio")
    private PaymentMethod method;

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public void setMethod(PaymentMethod method) {
        this.method = method;
    }
}
