package com.edu.parking_api.schedules.infrastructure.persistence;

import jakarta.persistence.*;

import java.time.LocalTime;
import java.util.UUID;

/**
 * Una fila por tramo de un día, o una sola fila con is_closed para un día cerrado.
 */
@Entity
@Table(name = "parking_schedules")
public class ParkingScheduleJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "parking_id", nullable = false)
    private UUID parkingId;

    // SMALLINT en la base: ISO, 1 = lunes ... 7 = domingo.
    @Column(name = "day_of_week", nullable = false)
    private short dayOfWeek;

    @Column(name = "opening_time")
    private LocalTime openingTime;

    @Column(name = "closing_time")
    private LocalTime closingTime;

    @Column(name = "closes_next_day", nullable = false)
    private boolean closesNextDay;

    @Column(name = "is_closed", nullable = false)
    private boolean closed;

    protected ParkingScheduleJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getParkingId() {
        return parkingId;
    }

    public void setParkingId(UUID parkingId) {
        this.parkingId = parkingId;
    }

    public short getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(short dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalTime getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(LocalTime openingTime) {
        this.openingTime = openingTime;
    }

    public LocalTime getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(LocalTime closingTime) {
        this.closingTime = closingTime;
    }

    public boolean isClosesNextDay() {
        return closesNextDay;
    }

    public void setClosesNextDay(boolean closesNextDay) {
        this.closesNextDay = closesNextDay;
    }

    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }
}
