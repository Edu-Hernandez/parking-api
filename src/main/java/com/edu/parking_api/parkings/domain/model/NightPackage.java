package com.edu.parking_api.parkings.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Paquete nocturno: precio fijo por una ventana horaria diaria, en hora local del estacionamiento.
 * Si {@code end} es menor que {@code start}, la ventana cruza la medianoche (20:00 a 08:00).
 * Las horas de una estadía que comienzan dentro de la ventana se cobran juntas por {@code rate}
 * como máximo, una vez por noche.
 */
public record NightPackage(BigDecimal rate, LocalTime start, LocalTime end) {

    // NUMERIC(10, 2): hasta 8 enteros y 2 decimales.
    private static final BigDecimal MAX_RATE = new BigDecimal("99999999.99");
    private static final int RATE_SCALE = 2;

    public NightPackage {
        if (rate == null) {
            throw new InvalidInputException("La tarifa del paquete nocturno es obligatoria");
        }
        if (rate.signum() < 0) {
            throw new InvalidInputException("La tarifa del paquete nocturno no puede ser negativa");
        }
        if (rate.compareTo(MAX_RATE) > 0) {
            throw new InvalidInputException(
                    "La tarifa del paquete nocturno no puede superar " + MAX_RATE.toPlainString());
        }
        if (rate.stripTrailingZeros().scale() > RATE_SCALE) {
            throw new InvalidInputException("La tarifa del paquete nocturno admite hasta 2 decimales");
        }
        if (start == null || end == null) {
            throw new InvalidInputException("El paquete nocturno necesita hora de inicio y de fin");
        }
        if (start.getSecond() != 0 || start.getNano() != 0 || end.getSecond() != 0 || end.getNano() != 0) {
            throw new InvalidInputException("Las horas del paquete nocturno se indican en horas y minutos");
        }
        if (start.equals(end)) {
            throw new InvalidInputException("El inicio y el fin del paquete nocturno no pueden coincidir");
        }
        // Ya se validó que no hay más de 2 decimales: aquí solo se fija la escala, sin redondear nada.
        rate = rate.setScale(RATE_SCALE, RoundingMode.UNNECESSARY);
    }

    public boolean crossesMidnight() {
        return end.isBefore(start);
    }

    /**
     * Si {@code local} cae dentro de la ventana, la fecha en la que esa ventana comenzó: la madrugada
     * de las 03:00 pertenece a la ventana que empezó el día anterior. Vacío si cae fuera.
     */
    public Optional<LocalDate> windowStartDate(LocalDateTime local) {
        LocalTime time = local.toLocalTime();
        if (!crossesMidnight()) {
            return !time.isBefore(start) && time.isBefore(end)
                    ? Optional.of(local.toLocalDate())
                    : Optional.empty();
        }
        if (!time.isBefore(start)) {
            return Optional.of(local.toLocalDate());
        }
        if (time.isBefore(end)) {
            return Optional.of(local.toLocalDate().minusDays(1));
        }
        return Optional.empty();
    }
}
