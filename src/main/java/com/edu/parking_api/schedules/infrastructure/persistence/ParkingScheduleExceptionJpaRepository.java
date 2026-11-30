package com.edu.parking_api.schedules.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ParkingScheduleExceptionJpaRepository
        extends JpaRepository<ParkingScheduleExceptionJpaEntity, UUID> {

    List<ParkingScheduleExceptionJpaEntity>
            findByParkingIdAndExceptionDateBetweenOrderByExceptionDateAscOpeningTimeAsc(
                    UUID parkingId, LocalDate from, LocalDate to);

    // Borrado en bloque por la misma razón que en ParkingScheduleJpaRepository.
    // Devuelve cuántas filas se eliminaron.
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ParkingScheduleExceptionJpaEntity e "
            + "where e.parkingId = :parkingId and e.exceptionDate = :date")
    int deleteByParkingIdAndDate(@Param("parkingId") UUID parkingId, @Param("date") LocalDate date);
}
