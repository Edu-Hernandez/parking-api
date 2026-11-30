package com.edu.parking_api.reservations.application.dto;

import com.edu.parking_api.customers.application.dto.CustomerData;
import com.edu.parking_api.reservations.domain.model.PaymentMethod;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Reserva registrada por un operador en el mostrador.
 *
 * <ul>
 *   <li>Cliente: {@code customerId} (existente) o {@code newCustomer} (se da de alta en el mismo paso), uno de los dos.</li>
 *   <li>Vehículo: {@code vehicleId} (de ese cliente) o {@code newVehicle} (se registra a su nombre). Con un cliente
 *       nuevo el vehículo siempre es nuevo.</li>
 *   <li>Horario: con {@code checkInNow} el vehículo ingresa ahora (el inicio es la hora actual y no se envía);
 *       sin él, {@code startAt} es obligatorio y la reserva queda confirmada.</li>
 *   <li>Pago: opcional; sin {@code amount} se cobra el total.</li>
 * </ul>
 */
public record CounterReservationCommand(
        UUID companyId,
        UUID parkingId,
        UUID spaceId,
        ReservationType type,
        Instant startAt,
        Instant endAt,
        boolean checkInNow,
        UUID customerId,
        CustomerData newCustomer,
        UUID vehicleId,
        RegisterVehicleCommand newVehicle,
        Payment payment
) {

    public record Payment(BigDecimal amount, PaymentMethod method) {}
}
