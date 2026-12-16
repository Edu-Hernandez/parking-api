package com.edu.parking_api.parkings.domain.repository;

import com.edu.parking_api.parkings.domain.model.ParkingLayout;

import java.util.Optional;
import java.util.UUID;

public interface ParkingLayoutRepository {

    Optional<ParkingLayout> findByParkingId(UUID parkingId);

    ParkingLayout save(ParkingLayout layout);
}
