package com.edu.parking_api.schedules.domain.model;

/** Por qué un estacionamiento no opera en el intervalo consultado. */
public enum NotOperatingReason {
    /** El estacionamiento está desactivado. */
    PARKING_INACTIVE,
    /** No tiene ningún horario semanal configurado. */
    SCHEDULE_NOT_CONFIGURED,
    /** Una excepción por fecha lo cierra. */
    CLOSED_BY_EXCEPTION,
    /** El día de la semana está cerrado. */
    CLOSED_DAY,
    /** El día tiene tramos, pero el intervalo se sale de ellos o cruza un hueco entre tramos. */
    OUTSIDE_HOURS
}
