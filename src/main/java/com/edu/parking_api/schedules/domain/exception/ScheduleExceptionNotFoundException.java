package com.edu.parking_api.schedules.domain.exception;

import com.edu.parking_api.exception.ResourceNotFoundException;

public class ScheduleExceptionNotFoundException extends ResourceNotFoundException {

    public ScheduleExceptionNotFoundException() {
        super("No hay una excepción de horario para esa fecha");
    }
}
