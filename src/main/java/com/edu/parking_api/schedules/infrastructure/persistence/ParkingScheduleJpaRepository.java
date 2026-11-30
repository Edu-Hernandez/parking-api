package com.edu.parking_api.schedules.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface ParkingScheduleJpaRepository extends JpaRepository<ParkingScheduleJpaEntity, UUID> {

    List<ParkingScheduleJpaEntity> findByParkingId(UUID parkingId);

    // Borrado en bloque: se ejecuta de inmediato. Un deleteBy derivado haría que Hibernate
    // inserte las filas nuevas antes de borrar las viejas y chocaría con los índices únicos.
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ParkingScheduleJpaEntity s where s.parkingId = :parkingId")
    void deleteAllByParkingId(@Param("parkingId") UUID parkingId);
}
