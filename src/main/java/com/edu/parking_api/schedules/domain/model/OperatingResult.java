package com.edu.parking_api.schedules.domain.model;

/** Resultado de consultar si un estacionamiento opera en un intervalo. {@code reason} es null si opera. */
public record OperatingResult(boolean operating, NotOperatingReason reason) {

    public static OperatingResult open() {
        return new OperatingResult(true, null);
    }

    public static OperatingResult closed(NotOperatingReason reason) {
        return new OperatingResult(false, reason);
    }
}
