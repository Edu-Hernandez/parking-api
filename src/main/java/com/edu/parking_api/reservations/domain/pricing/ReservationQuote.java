package com.edu.parking_api.reservations.domain.pricing;

import com.edu.parking_api.reservations.domain.model.ReservationType;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Presupuesto de una reserva: el intervalo, las condiciones de tarifa con las que se calculó el importe
 * y el total resultante. La reserva guarda estos datos como instantánea.
 */
public record ReservationQuote(
        ReservationType type,
        Instant startAt,
        Instant endAt,
        PricingTerms terms,
        String currency,
        BigDecimal total
) {}
