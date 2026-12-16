package com.edu.parking_api.parkings.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ParkingLayoutJpaRepository extends JpaRepository<ParkingLayoutJpaEntity, UUID> {
}
