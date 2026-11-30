package com.edu.parking_api.parkings.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Currency;
import java.util.Locale;

/**
 * Configuración de tarifas del estacionamiento: la moneda y, opcionalmente, un paquete nocturno.
 * Las tarifas por hora y por día están en cada espacio. Todas incluyen impuestos.
 *
 * @param nightPackage null si el estacionamiento no tiene paquete nocturno
 */
public record ParkingPricing(String currency, NightPackage nightPackage) {

    public static final String DEFAULT_CURRENCY = "PEN";

    public ParkingPricing {
        currency = normalizeCurrency(currency);
    }

    /** Moneda por defecto y sin paquete nocturno. */
    public static ParkingPricing standard() {
        return new ParkingPricing(DEFAULT_CURRENCY, null);
    }

    /**
     * Los tres datos del paquete nocturno van juntos o ninguno: sin tarifa, inicio ni fin, no hay paquete.
     */
    public static ParkingPricing of(String currency, BigDecimal nightRate, LocalTime nightStart, LocalTime nightEnd) {
        if (nightRate == null && nightStart == null && nightEnd == null) {
            return new ParkingPricing(currency, null);
        }
        return new ParkingPricing(currency, new NightPackage(nightRate, nightStart, nightEnd));
    }

    public boolean hasNightPackage() {
        return nightPackage != null;
    }

    private static String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            throw new InvalidInputException("La moneda es obligatoria");
        }
        String code = currency.trim().toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(code);
        } catch (IllegalArgumentException ex) {
            throw new InvalidInputException("La moneda debe ser un código ISO 4217 válido, por ejemplo PEN");
        }
        return code;
    }
}
