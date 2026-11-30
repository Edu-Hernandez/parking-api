package com.edu.parking_api.reservations.domain.model;

/** Medio con el que se registra un cobro. Los valores coinciden con la restricción de la base. */
public enum PaymentMethod {
    CASH,
    CARD,
    TRANSFER,
    DIGITAL_WALLET
}
