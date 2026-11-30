package com.edu.parking_api.reservations.application.dto;

import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.reservations.domain.model.Reservation;

/**
 * Una reserva con su lugar y, en la vista de la empresa, su cliente. {@code customer} es null si la
 * reserva es de un usuario de la plataforma (autoservicio): sus datos personales no se exponen a la
 * empresa, ni la vista del propio dueño los necesita.
 */
public record ReservationDetails(Reservation reservation, Customer customer, ReservationPlace place) {}
