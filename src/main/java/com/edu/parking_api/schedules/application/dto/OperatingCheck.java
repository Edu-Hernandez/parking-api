package com.edu.parking_api.schedules.application.dto;

import com.edu.parking_api.schedules.domain.model.NotOperatingReason;

/** Respuesta de la consulta de operación. {@code reason} es null si opera. */
public record OperatingCheck(boolean operating, NotOperatingReason reason, String timezone) {}
