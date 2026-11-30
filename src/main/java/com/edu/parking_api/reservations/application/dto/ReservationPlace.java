package com.edu.parking_api.reservations.application.dto;

import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;

import java.util.UUID;

/** Dónde es la reserva: el estacionamiento y la plaza, con los datos que identifican el lugar. */
public record ReservationPlace(UUID parkingId, String parkingName, UUID spaceId, String spaceCode) {

    public static ReservationPlace of(Parking parking, ParkingSpace space) {
        return new ReservationPlace(parking.getId(), parking.getName(), space.getId(), space.getCode());
    }
}
