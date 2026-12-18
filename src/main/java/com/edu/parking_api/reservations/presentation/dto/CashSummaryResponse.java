package com.edu.parking_api.reservations.presentation.dto;

import com.edu.parking_api.reservations.domain.model.CashSummary;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CashSummaryResponse(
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
        List<PaymentMethodItem> byPaymentMethod,
        List<ParkingItem> byParking,
        List<FrequentCustomerItem> frequentCustomers
) {
    public record PaymentMethodItem(PaymentMethod method, BigDecimal amount, long count) {}

    public record ParkingItem(
            UUID parkingId,
            String parkingName,
            BigDecimal collectedAmount,
            BigDecimal pendingBalance,
            long reservationsCount
    ) {}

    public record FrequentCustomerItem(
            String clientType,
            UUID clientId,
            String fullName,
            String documentNumber,
            long visitsCount,
            BigDecimal totalPaid,
            Instant lastVisitAt
    ) {}

    public static CashSummaryResponse from(CashSummary summary) {
        return new CashSummaryResponse(
                summary.from(),
                summary.to(),
                summary.currency(),
                summary.totalCollected(),
                summary.pendingBalance(),
                summary.totalBilled(),
                summary.reservationsCount(),
                summary.completedCount(),
                summary.inProgressCount(),
                summary.confirmedCount(),
                summary.cancelledCount(),
                summary.noShowCount(),
                summary.byPaymentMethod().stream()
                        .map(m -> new PaymentMethodItem(m.method(), m.amount(), m.count()))
                        .toList(),
                summary.byParking().stream()
                        .map(p -> new ParkingItem(
                                p.parkingId(),
                                p.parkingName(),
                                p.collectedAmount(),
                                p.pendingBalance(),
                                p.reservationsCount()))
                        .toList(),
                summary.frequentCustomers().stream()
                        .map(c -> new FrequentCustomerItem(
                                c.clientType(),
                                c.clientId(),
                                c.fullName(),
                                c.documentNumber(),
                                c.visitsCount(),
                                c.totalPaid(),
                                c.lastVisitAt()))
                        .toList()
        );
    }
}
