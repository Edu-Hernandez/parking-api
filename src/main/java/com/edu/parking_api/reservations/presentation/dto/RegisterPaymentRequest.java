package com.edu.parking_api.reservations.presentation.dto;

import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Cobro de una reserva. El monto se suma a lo ya pagado y no puede superar el saldo pendiente.
 *
 * <p>{@code @NotNull} aquí es una regla de validación de entrada: el campo llega nulo si el cliente lo
 * omite, por eso no se marca el getter ni el setter como no nulos.
 */
@SuppressWarnings({"NullableProblems", "NotNullFieldNotInitialized"})
public class RegisterPaymentRequest {

    @NotNull(message = "El monto es obligatorio")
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
