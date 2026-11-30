package com.edu.parking_api.reservations.domain.exception;

import com.edu.parking_api.exception.BusinessException;

import java.math.BigDecimal;

/** El cobro supera lo que falta por pagar de la reserva. */
public class PaymentExceedsBalanceException extends BusinessException {

    public PaymentExceedsBalanceException(BigDecimal balanceDue) {
        super("El monto supera el saldo pendiente de la reserva (" + balanceDue.toPlainString() + ")");
    }
}
