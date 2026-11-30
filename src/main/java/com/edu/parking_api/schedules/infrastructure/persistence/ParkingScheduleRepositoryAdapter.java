package com.edu.parking_api.schedules.infrastructure.persistence;

import com.edu.parking_api.schedules.domain.model.WeeklySchedule;
import com.edu.parking_api.schedules.domain.repository.ParkingScheduleRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Repository
public class ParkingScheduleRepositoryAdapter implements ParkingScheduleRepository {

    private final ParkingScheduleJpaRepository scheduleJpaRepository;

    public ParkingScheduleRepositoryAdapter(ParkingScheduleJpaRepository scheduleJpaRepository) {
        this.scheduleJpaRepository = scheduleJpaRepository;
    }

    @Override
    public WeeklySchedule findByParkingId(UUID parkingId) {
        return ParkingSchedulePersistenceMapper.toWeeklySchedule(scheduleJpaRepository.findByParkingId(parkingId));
    }

    @Override
    @Transactional
    public void replace(UUID parkingId, WeeklySchedule schedule) {
        scheduleJpaRepository.deleteAllByParkingId(parkingId);
        scheduleJpaRepository.saveAll(ParkingSchedulePersistenceMapper.toEntities(parkingId, schedule));
    }
}
