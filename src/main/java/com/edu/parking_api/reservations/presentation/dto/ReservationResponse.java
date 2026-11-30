package com.edu.parking_api.reservations.presentation.dto;

import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.parkings.domain.model.NightPackage;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.application.dto.ReservationPlace;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.model.PaymentStatus;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.vehicles.domain.model.VehicleType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Reserva con su lugar, importe, pago y las condiciones de tarifa con las que se calculó. {@code customer}
 * solo viene en la vista de la empresa y solo si la reserva es de un cliente de mostrador.
 */
public record ReservationResponse(
        UUID id,
        PlaceSummary place,
        UUID vehicleId,
        String licensePlate,
        VehicleType vehicleType,
        ReservationType reservationType,
        ReservationStatus status,
        Instant startAt,
        Instant endAt,
        Instant checkedInAt,
        Instant checkedOutAt,
        String currency,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal balanceDue,
        PaymentStatus paymentStatus,
        PaymentMethod paymentMethod,
        Instant paidAt,
        RateSnapshot rates,
        CustomerSummary customer,
        Instant createdAt,
        Instant updatedAt
) {

    public record PlaceSummary(UUID parkingId, String parkingName, UUID spaceId, String spaceCode) {}

    public record RateSnapshot(
            BigDecimal hourlyRate,
            BigDecimal dailyRate,
            NightPackageSnapshot nightPackage,
            String timezone
    ) {}

    public record NightPackageSnapshot(BigDecimal rate, String startsAt, String endsAt) {}

    public record CustomerSummary(
            UUID id,
            DocumentType documentType,
            String documentNumber,
            String firstName,
            String lastName,
            String phone
    ) {}

    public static ReservationResponse from(ReservationDetails details) {
        Customer customer = details.customer();
        CustomerSummary summary = customer == null
                ? null
                : new CustomerSummary(
                        customer.getId(),
                        customer.getDocumentType(),
                        customer.getDocumentNumber(),
                        customer.getFirstName(),
                        customer.getLastName(),
                        customer.getPhone());
        return build(details.reservation(), details.place(), summary);
    }

    private static ReservationResponse build(Reservation reservation, ReservationPlace place, CustomerSummary customer) {
        NightPackage night = reservation.getNightPackageSnapshot();
        return new ReservationResponse(
                reservation.getId(),
                new PlaceSummary(place.parkingId(), place.parkingName(), place.spaceId(), place.spaceCode()),
                reservation.getVehicleId(),
                reservation.getLicensePlate(),
                reservation.getVehicleType(),
                reservation.getType(),
                reservation.getStatus(),
                reservation.getStartAt(),
                reservation.getEndAt(),
                reservation.getCheckedInAt(),
                reservation.getCheckedOutAt(),
                reservation.getCurrency(),
                reservation.getTotalAmount(),
                reservation.getPaidAmount(),
                reservation.balanceDue(),
                reservation.paymentStatus(),
                reservation.getPaymentMethod(),
                reservation.getPaidAt(),
                new RateSnapshot(
                        reservation.getHourlyRateSnapshot(),
                        reservation.getDailyRateSnapshot(),
                        night == null
                                ? null
                                : new NightPackageSnapshot(night.rate(), night.start().toString(), night.end().toString()),
                        reservation.getTimezoneSnapshot()),
                customer,
                reservation.getCreatedAt(),
                reservation.getUpdatedAt()
        );
    }
}
