package com.edu.parking_api.reservations.domain.model;

import java.util.Arrays;
import java.util.List;

/**
 * Estado de una reserva. Es independiente del pago: una reserva ocupa la plaza desde que se
 * registra, se haya pagado o no.
 *
 * <p>Bloquean la capacidad de la plaza: PENDING (retiene cupo a la espera de confirmación),
 * CONFIRMED e IN_PROGRESS. Los estados terminales (COMPLETED, CANCELLED, NO_SHOW) la liberan.
 * La misma lista está en la restricción reservations_no_overlapping_active de la base.
 */
public enum ReservationStatus {
    PENDING(true),
    CONFIRMED(true),
    IN_PROGRESS(true),
    COMPLETED(false),
    CANCELLED(false),
    NO_SHOW(false);

    private final boolean blocksCapacity;

    ReservationStatus(boolean blocksCapacity) {
        this.blocksCapacity = blocksCapacity;
    }

    public boolean blocksCapacity() {
        return blocksCapacity;
    }

    /** Estados que bloquean capacidad, en el orden de declaración. */
    public static List<ReservationStatus> blocking() {
        return Arrays.stream(values()).filter(ReservationStatus::blocksCapacity).toList();
    }
}
