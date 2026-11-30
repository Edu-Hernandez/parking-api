package com.edu.parking_api.reservations.domain.model;

/**
 * Códigos de permiso que el código necesita nombrar. Aplican a las operaciones de mostrador de una
 * empresa; el usuario que reserva por su cuenta solo opera sobre sus propias reservas.
 */
public final class ReservationPermissions {

    public static final String VIEW = "RESERVATIONS_VIEW";
    public static final String CREATE = "RESERVATIONS_CREATE";
    public static final String CHECK_IN_OUT = "RESERVATIONS_CHECK_IN_OUT";
    public static final String REGISTER_PAYMENT = "RESERVATIONS_REGISTER_PAYMENT";
    public static final String CANCEL = "RESERVATIONS_CANCEL";

    private ReservationPermissions() {}
}
