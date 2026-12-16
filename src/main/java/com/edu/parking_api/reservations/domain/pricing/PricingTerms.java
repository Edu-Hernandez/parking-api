package com.edu.parking_api.reservations.domain.pricing;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.parkings.domain.model.NightPackage;
import com.edu.parking_api.reservations.domain.model.ReservationType;

import java.math.BigDecimal;
import java.time.ZoneId;

/**
 * Condiciones con las que se calcula un importe: lo que se guarda como instantánea en la reserva.
 * Con los mismos términos y el mismo intervalo, el total es siempre el mismo, aunque después cambien
 * las tarifas del espacio o el paquete nocturno del estacionamiento.
 *
 * @param hourlyRate   obligatoria si el tipo es HOURLY
 * @param dailyRate    obligatoria si el tipo es DAILY
 * @param nightPackage null si no hay paquete nocturno; solo aplica a HOURLY
 * @param zone         zona horaria del estacionamiento: define cuándo empieza y termina la noche
 */
public record PricingTerms(
        ReservationType type,
        BigDecimal hourlyRate,
        BigDecimal dailyRate,
        NightPackage nightPackage,
        ZoneId zone
) {

    public PricingTerms {
        if (type == null) {
            throw new InvalidInputException("El tipo de reserva es obligatorio");
        }
        if (zone == null) {
            throw new InvalidInputException("La zona horaria es obligatoria para calcular el importe");
        }
        if (type == ReservationType.HOURLY && hourlyRate == null) {
            throw new InvalidInputException("El espacio no tiene tarifa por hora");
        }
        if (type == ReservationType.OVERNIGHT && nightPackage == null) {
            throw new InvalidInputException("El estacionamiento no tiene tarifa nocturna configurada");
        }
        if (type == ReservationType.OVERNIGHT && hourlyRate == null) {
            throw new InvalidInputException("El espacio no tiene tarifa por hora para horas adicionales");
        }
        if (type == ReservationType.DAILY && dailyRate == null) {
            throw new InvalidInputException("El espacio no tiene tarifa por día");
        }
    }
}
