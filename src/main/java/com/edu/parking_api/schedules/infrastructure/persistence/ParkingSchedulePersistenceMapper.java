package com.edu.parking_api.schedules.infrastructure.persistence;

import com.edu.parking_api.schedules.domain.model.DaySchedule;
import com.edu.parking_api.schedules.domain.model.ScheduleException;
import com.edu.parking_api.schedules.domain.model.ScheduleRange;
import com.edu.parking_api.schedules.domain.model.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class ParkingSchedulePersistenceMapper {

    private ParkingSchedulePersistenceMapper() {}

    // ---- Horario semanal ----

    static List<ParkingScheduleJpaEntity> toEntities(UUID parkingId, WeeklySchedule schedule) {
        List<ParkingScheduleJpaEntity> entities = new ArrayList<>();
        // Solo los días que figuran: un día sin filas es un día cerrado.
        for (DaySchedule entry : schedule.entries()) {
            if (entry.closed()) {
                entities.add(weeklyRow(parkingId, entry.day(), null, true));
            }
            for (ScheduleRange range : entry.ranges()) {
                entities.add(weeklyRow(parkingId, entry.day(), range, false));
            }
        }
        return entities;
    }

    private static ParkingScheduleJpaEntity weeklyRow(
            UUID parkingId, DayOfWeek day, ScheduleRange range, boolean closed) {
        ParkingScheduleJpaEntity entity = new ParkingScheduleJpaEntity();
        entity.setParkingId(parkingId);
        entity.setDayOfWeek((short) day.getValue());
        entity.setClosed(closed);
        if (range != null) {
            entity.setOpeningTime(range.opening());
            entity.setClosingTime(range.closing());
            entity.setClosesNextDay(range.closesNextDay());
        }
        return entity;
    }

    static WeeklySchedule toWeeklySchedule(List<ParkingScheduleJpaEntity> rows) {
        if (rows.isEmpty()) {
            return WeeklySchedule.notConfigured();
        }
        Map<DayOfWeek, List<ScheduleRange>> rangesByDay = new EnumMap<>(DayOfWeek.class);
        for (ParkingScheduleJpaEntity row : rows) {
            List<ScheduleRange> ranges = rangesByDay.computeIfAbsent(
                    DayOfWeek.of(row.getDayOfWeek()), day -> new ArrayList<>());
            if (!row.isClosed()) {
                ranges.add(new ScheduleRange(row.getOpeningTime(), row.getClosingTime(), row.isClosesNextDay()));
            }
        }
        List<DaySchedule> days = new ArrayList<>();
        rangesByDay.forEach((day, ranges) ->
                days.add(ranges.isEmpty() ? DaySchedule.closedDay(day) : DaySchedule.open(day, ranges)));
        return WeeklySchedule.of(days);
    }

    // ---- Excepciones ----

    static List<ParkingScheduleExceptionJpaEntity> toEntities(UUID parkingId, ScheduleException exception) {
        List<ParkingScheduleExceptionJpaEntity> entities = new ArrayList<>();
        if (exception.closed()) {
            entities.add(exceptionRow(parkingId, exception, null));
        }
        for (ScheduleRange range : exception.ranges()) {
            entities.add(exceptionRow(parkingId, exception, range));
        }
        return entities;
    }

    private static ParkingScheduleExceptionJpaEntity exceptionRow(
            UUID parkingId, ScheduleException exception, ScheduleRange range) {
        ParkingScheduleExceptionJpaEntity entity = new ParkingScheduleExceptionJpaEntity();
        entity.setParkingId(parkingId);
        entity.setExceptionDate(exception.date());
        entity.setReason(exception.reason());
        entity.setClosed(range == null);
        if (range != null) {
            entity.setOpeningTime(range.opening());
            entity.setClosingTime(range.closing());
            entity.setClosesNextDay(range.closesNextDay());
        }
        return entity;
    }

    // Las filas llegan ordenadas por fecha; se agrupan por fecha conservando ese orden.
    static List<ScheduleException> toExceptions(List<ParkingScheduleExceptionJpaEntity> rows) {
        Map<LocalDate, List<ParkingScheduleExceptionJpaEntity>> byDate = new LinkedHashMap<>();
        for (ParkingScheduleExceptionJpaEntity row : rows) {
            byDate.computeIfAbsent(row.getExceptionDate(), date -> new ArrayList<>()).add(row);
        }
        List<ScheduleException> exceptions = new ArrayList<>();
        byDate.forEach((date, dateRows) -> {
            boolean closed = dateRows.stream().anyMatch(ParkingScheduleExceptionJpaEntity::isClosed);
            List<ScheduleRange> ranges = closed ? List.of() : dateRows.stream()
                    .map(row -> new ScheduleRange(row.getOpeningTime(), row.getClosingTime(), row.isClosesNextDay()))
                    .toList();
            exceptions.add(new ScheduleException(date, dateRows.get(0).getReason(), closed, ranges));
        });
        return exceptions;
    }
}
