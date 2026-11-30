package com.edu.parking_api.reservations.domain.model;

/**
 * Estado de pago de una reserva. No se guarda: se calcula comparando lo cobrado con el total, de modo
 * que siempre es coherente aunque el total cambie (por ejemplo, por exceso de tiempo al salir).
 */
public enum PaymentStatus {
    UNPAID,
    PARTIAL,
    PAID
}
