package com.edu.parking_api.reservations.domain.model;

/**
 * Modalidad de cobro de la reserva:
 * - HOURLY: siempre tarifa por hora, sin importar si es día o noche.
 * - OVERNIGHT: tarifa nocturna para la ventana configurada + horas extra fuera de esa ventana.
 * - DAILY: tarifa diaria por bloques de 24 horas.
 */
public enum ReservationType {
    HOURLY,
    OVERNIGHT,
    DAILY
}
