package com.edu.parking_api.reservations.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CashSummary(
        Instant from,
        Instant to,
        String currency,
        BigDecimal totalCollected,
        BigDecimal pendingBalance,
        BigDecimal totalBilled,
        long reservationsCount,
        long completedCount,
        long inProgressCount,
        long confirmedCount,
        long cancelledCount,
        long noShowCount,
        List<PaymentMethodSummary> byPaymentMethod,
        List<ParkingCashSummary> byParking,
        List<FrequentCustomerSummary> frequentCustomers
) {
    public record PaymentMethodSummary(
            PaymentMethod method,
            BigDecimal amount,
            long count
    ) {}

    public record ParkingCashSummary(
            UUID parkingId,
            String parkingName,
            BigDecimal collectedAmount,
            BigDecimal pendingBalance,
            long reservationsCount
    ) {}

    public record FrequentCustomerSummary(
            String clientType,
            UUID clientId,
            String fullName,
            String documentNumber,
            long visitsCount,
            BigDecimal totalPaid,
            Instant lastVisitAt
    ) {}
}
