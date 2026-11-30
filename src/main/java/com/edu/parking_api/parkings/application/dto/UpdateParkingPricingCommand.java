package com.edu.parking_api.parkings.application.dto;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Reemplaza la configuración de tarifas. Si {@code nightRate}, {@code nightStart} y {@code nightEnd}
 * van en null, el estacionamiento queda sin paquete nocturno.
 */
public record UpdateParkingPricingCommand(
        UUID companyId,
        UUID parkingId,
        String currency,
        BigDecimal nightRate,
        LocalTime nightStart,
        LocalTime nightEnd
) {}
