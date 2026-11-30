package com.edu.parking_api.parkings.presentation.dto;

import java.math.BigDecimal;

/**
 * Configuración de tarifas del estacionamiento. {@code nightPackage} es null si no tiene paquete nocturno.
 * Las horas van en HH:mm, en la hora local del estacionamiento.
 */
public record PricingResponse(String currency, NightPackageResponse nightPackage) {

    public record NightPackageResponse(BigDecimal rate, String startsAt, String endsAt) {}
}
