package com.edu.parking_api.schedules.domain.repository;

import com.edu.parking_api.schedules.domain.model.ScheduleException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ScheduleExceptionRepository {

    // Crea la excepción de esa fecha o reemplaza la que había, de forma atómica.
    void replace(UUID parkingId, ScheduleException exception);

    // Devuelve true si había una excepción y se eliminó.
    boolean deleteByParkingIdAndDate(UUID parkingId, LocalDate date);

    // from y to null no acotan. Los extremos son inclusivos. Orden: por fecha ascendente.
    List<ScheduleException> findByParkingId(UUID parkingId, LocalDate from, LocalDate to);
}
