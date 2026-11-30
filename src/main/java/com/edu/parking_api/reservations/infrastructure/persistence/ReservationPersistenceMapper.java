package com.edu.parking_api.reservations.infrastructure.persistence;

import com.edu.parking_api.parkings.domain.model.NightPackage;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.vehicles.domain.model.VehicleType;

final class ReservationPersistenceMapper {

    private ReservationPersistenceMapper() {}

    static ReservationJpaEntity toJpaEntity(Reservation reservation) {
        ReservationJpaEntity entity = new ReservationJpaEntity();
        entity.setId(reservation.getId());
        entity.setParkingSpaceId(reservation.getParkingSpaceId());
        entity.setUserId(reservation.getUserId());
        entity.setCustomerId(reservation.getCustomerId());
        entity.setVehicleId(reservation.getVehicleId());
        entity.setLicensePlate(reservation.getLicensePlate());
        entity.setVehicleType(reservation.getVehicleType().name());
        entity.setReservationType(reservation.getType().name());
        entity.setStartAt(reservation.getStartAt());
        entity.setEndAt(reservation.getEndAt());
        entity.setHourlyRateSnapshot(reservation.getHourlyRateSnapshot());
        entity.setDailyRateSnapshot(reservation.getDailyRateSnapshot());
        NightPackage night = reservation.getNightPackageSnapshot();
        if (night != null) {
            entity.setNightRateSnapshot(night.rate());
            entity.setNightStartSnapshot(night.start());
            entity.setNightEndSnapshot(night.end());
        }
        entity.setCurrency(reservation.getCurrency());
        entity.setTimezoneSnapshot(reservation.getTimezoneSnapshot());
        entity.setTotalAmount(reservation.getTotalAmount());
        entity.setStatus(reservation.getStatus().name());
        entity.setCheckedInAt(reservation.getCheckedInAt());
        entity.setCheckedOutAt(reservation.getCheckedOutAt());
        entity.setPaidAmount(reservation.getPaidAmount());
        entity.setPaymentMethod(reservation.getPaymentMethod() == null ? null : reservation.getPaymentMethod().name());
        entity.setPaidAt(reservation.getPaidAt());
        entity.setCreatedAt(reservation.getCreatedAt());
        entity.setUpdatedAt(reservation.getUpdatedAt());
        entity.setVersion(reservation.getVersion());
        return entity;
    }

    static Reservation toDomain(ReservationJpaEntity entity) {
        NightPackage night = entity.getNightRateSnapshot() == null
                ? null
                : new NightPackage(
                        entity.getNightRateSnapshot(), entity.getNightStartSnapshot(), entity.getNightEndSnapshot());
        return Reservation.reconstitute(new Reservation.State(
                entity.getId(),
                entity.getParkingSpaceId(),
                entity.getUserId(),
                entity.getCustomerId(),
                entity.getVehicleId(),
                entity.getLicensePlate(),
                VehicleType.valueOf(entity.getVehicleType()),
                ReservationType.valueOf(entity.getReservationType()),
                entity.getStartAt(),
                entity.getEndAt(),
                entity.getHourlyRateSnapshot(),
                entity.getDailyRateSnapshot(),
                night,
                entity.getCurrency(),
                entity.getTimezoneSnapshot(),
                entity.getTotalAmount(),
                ReservationStatus.valueOf(entity.getStatus()),
                entity.getCheckedInAt(),
                entity.getCheckedOutAt(),
                entity.getPaidAmount(),
                entity.getPaymentMethod() == null ? null : PaymentMethod.valueOf(entity.getPaymentMethod()),
                entity.getPaidAt(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getVersion()
        ));
    }
}
