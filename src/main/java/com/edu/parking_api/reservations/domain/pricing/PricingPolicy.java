package com.edu.parking_api.reservations.domain.pricing;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.parkings.domain.model.NightPackage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Política de cálculo de importes. Es una función pura: el total depende solo de los términos y del
 * intervalo, nunca del reloj ni de la base de datos, así que es reproducible.
 *
 * <p>Reglas:
 * <ul>
 *   <li><b>Moneda e impuestos:</b> las tarifas incluyen impuestos y están en la moneda del estacionamiento;
 *       aquí no hay desglose.</li>
 *   <li><b>Redondeo:</b> el total se expresa con 2 decimales (HALF_UP). Las tarifas ya tienen como máximo 2
 *       decimales, así que no hay pérdida.</li>
 *   <li><b>Fracciones de hora (HOURLY):</b> la estadía se cuenta en horas completas desde el ingreso y la
 *       última hora, aunque sea parcial, se cobra entera. Mínimo una hora.</li>
 *   <li><b>Por horas de día o de noche (HOURLY):</b> cada hora se cobra a la tarifa por hora, sin importar
 *       si cae dentro de la ventana nocturna.</li>
 *   <li><b>Paquete nocturno (OVERNIGHT):</b> las horas que comienzan dentro de la ventana nocturna de una
 *       misma noche se cobran juntas por la tarifa del paquete nocturno; las horas fuera de la ventana se
 *       cobran por hora.</li>
 *   <li><b>Día completo (DAILY):</b> se cobra un día por cada bloque de 24 horas, redondeando hacia
 *       arriba. El paquete nocturno no aplica.</li>
 *   <li><b>Más de 24 horas:</b> una reserva por hora no se topa con la tarifa diaria; cada hora cuenta.
 *       Para estadías largas existe el tipo DAILY.</li>
 *   <li>Los bloques son de 24 o 60 minutos reales: un cambio de horario de verano no los altera, solo
 *       cambia qué hora local cae dentro de la noche.</li>
 * </ul>
 */
public final class PricingPolicy {

    /** Estadía máxima que se puede calcular. */
    public static final Duration MAX_STAY = Duration.ofDays(366);

    private static final int AMOUNT_SCALE = 2;
    private static final long NANOS_PER_HOUR = Duration.ofHours(1).toNanos();
    private static final long NANOS_PER_DAY = Duration.ofDays(1).toNanos();

    private PricingPolicy() {}

    public static BigDecimal total(PricingTerms terms, Instant start, Instant end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new InvalidInputException("El inicio de la reserva debe ser anterior a su fin");
        }
        Duration stay = Duration.between(start, end);
        if (stay.compareTo(MAX_STAY) > 0) {
            throw new InvalidInputException("La reserva no puede superar los 366 días");
        }

        BigDecimal total = switch (terms.type()) {
            case HOURLY -> hourlyTotal(terms, stay);
            case OVERNIGHT -> overnightTotal(terms, start, stay);
            case DAILY -> terms.dailyRate().multiply(BigDecimal.valueOf(ceilDiv(stay.toNanos(), NANOS_PER_DAY)));
        };
        return total.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal hourlyTotal(PricingTerms terms, Duration stay) {
        long blocks = ceilDiv(stay.toNanos(), NANOS_PER_HOUR);
        return terms.hourlyRate().multiply(BigDecimal.valueOf(blocks));
    }

    private static BigDecimal overnightTotal(PricingTerms terms, Instant start, Duration stay) {
        BigDecimal hourlyRate = terms.hourlyRate();
        NightPackage nightPackage = terms.nightPackage();
        long blocks = ceilDiv(stay.toNanos(), NANOS_PER_HOUR);

        long regularBlocks = 0;
        Map<LocalDate, Long> nightBlocksByNight = new HashMap<>();
        for (long block = 0; block < blocks; block++) {
            Instant blockStart = start.plus(Duration.ofHours(block));
            LocalDateTime local = blockStart.atZone(terms.zone()).toLocalDateTime();
            Optional<LocalDate> night = nightPackage.windowStartDate(local);
            if (night.isPresent()) {
                nightBlocksByNight.merge(night.get(), 1L, Long::sum);
            } else {
                regularBlocks++;
            }
        }

        long nights = Math.max(1L, nightBlocksByNight.size());
        BigDecimal nightsCost = nightPackage.rate().multiply(BigDecimal.valueOf(nights));
        BigDecimal extraHoursCost = hourlyRate.multiply(BigDecimal.valueOf(regularBlocks));
        return nightsCost.add(extraHoursCost);
    }

    private static long ceilDiv(long dividend, long divisor) {
        return Math.ceilDiv(dividend, divisor);
    }
}
