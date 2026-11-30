package com.edu.parking_api.schedules.domain.repository;

import com.edu.parking_api.schedules.domain.model.WeeklySchedule;

import java.util.UUID;

public interface ParkingScheduleRepository {

    // Sin filas devuelve WeeklySchedule.notConfigured().
    WeeklySchedule findByParkingId(UUID parkingId);

    // Reemplaza la semana completa de forma atómica: borra lo anterior y guarda lo nuevo.
    void replace(UUID parkingId, WeeklySchedule schedule);
}
