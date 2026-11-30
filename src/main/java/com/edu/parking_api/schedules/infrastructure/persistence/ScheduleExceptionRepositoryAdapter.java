package com.edu.parking_api.schedules.infrastructure.persistence;

import com.edu.parking_api.schedules.domain.model.ScheduleException;
import com.edu.parking_api.schedules.domain.repository.ScheduleExceptionRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public class ScheduleExceptionRepositoryAdapter implements ScheduleExceptionRepository {

    // Extremos amplios para "sin límite": las fechas siempre caben en una columna date.
    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(9999, 12, 31);

    private final ParkingScheduleExceptionJpaRepository exceptionJpaRepository;

    public ScheduleExceptionRepositoryAdapter(ParkingScheduleExceptionJpaRepository exceptionJpaRepository) {
        this.exceptionJpaRepository = exceptionJpaRepository;
    }

    @Override
    @Transactional
    public void replace(UUID parkingId, ScheduleException exception) {
        exceptionJpaRepository.deleteByParkingIdAndDate(parkingId, exception.date());
        exceptionJpaRepository.saveAll(ParkingSchedulePersistenceMapper.toEntities(parkingId, exception));
    }

    @Override
    @Transactional
    public boolean deleteByParkingIdAndDate(UUID parkingId, LocalDate date) {
        return exceptionJpaRepository.deleteByParkingIdAndDate(parkingId, date) > 0;
    }

    @Override
    public List<ScheduleException> findByParkingId(UUID parkingId, LocalDate from, LocalDate to) {
        return ParkingSchedulePersistenceMapper.toExceptions(
                exceptionJpaRepository.findByParkingIdAndExceptionDateBetweenOrderByExceptionDateAscOpeningTimeAsc(
                        parkingId,
                        from == null ? MIN_DATE : from,
                        to == null ? MAX_DATE : to));
    }
}
