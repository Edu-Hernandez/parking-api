package com.edu.parking_api.reservations.application;

import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.parkings.domain.exception.ParkingNotActiveException;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingStatus;
import com.edu.parking_api.reservations.domain.exception.ParkingNotOperatingException;
import com.edu.parking_api.reservations.domain.exception.SpaceNotAvailableException;
import com.edu.parking_api.reservations.domain.model.ReservationType;
import com.edu.parking_api.reservations.domain.pricing.PricingPolicy;
import com.edu.parking_api.reservations.domain.pricing.PricingTerms;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import com.edu.parking_api.schedules.application.CheckOperatingUseCase;
import com.edu.parking_api.schedules.application.dto.OperatingCheck;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Valida que una plaza se pueda reservar en un intervalo y calcula el importe. Lo comparten la reserva de
 * autoservicio y la de mostrador; no autoriza, quien lo usa ya comprobó permisos y ámbito.
 *
 * <p>El total siempre lo calcula el servidor con las tarifas vigentes de la plaza y del estacionamiento;
 * el cliente nunca lo envía. La comprobación de ocupación evita el error habitual, pero la garantía final
 * frente a reservas simultáneas es la restricción de exclusión de la base de datos.
 */
@Component
public class ReservationQuoter {

    /** Margen para el inicio de una reserva: el reloj del cliente y el del servidor no coinciden al segundo. */
    static final Duration START_GRACE = Duration.ofMinutes(5);

    private final CheckOperatingUseCase checkOperating;
    private final SpaceOccupancy spaceOccupancy;
    private final Clock clock;

    public ReservationQuoter(CheckOperatingUseCase checkOperating, SpaceOccupancy spaceOccupancy, Clock clock) {
        this.checkOperating = checkOperating;
        this.spaceOccupancy = spaceOccupancy;
        this.clock = clock;
    }

    public ReservationQuote quote(
            Parking parking,
            ParkingSpace space,
            VehicleType vehicleType,
            ReservationType type,
            Instant startAt,
            Instant endAt) {
        if (type == null) {
            throw new InvalidInputException("El tipo de reserva es obligatorio");
        }
        if (vehicleType == null) {
            throw new InvalidInputException("El tipo de vehículo es obligatorio");
        }
        if (startAt == null || endAt == null || !startAt.isBefore(endAt)) {
            throw new InvalidInputException("El inicio de la reserva debe ser anterior a su fin");
        }
        if (startAt.isBefore(clock.instant().minus(START_GRACE))) {
            throw new InvalidInputException("El inicio de la reserva no puede estar en el pasado");
        }
        if (parking.getStatus() != ParkingStatus.ACTIVE) {
            throw new ParkingNotActiveException();
        }
        if (space.getStatus() != SpaceStatus.AVAILABLE) {
            throw new SpaceNotAvailableException("La plaza no está habilitada para recibir reservas");
        }
        if (!vehicleType.name().equals(space.getSpaceType().name())) {
            throw new InvalidInputException("El tipo de vehículo no coincide con el tipo de plaza");
        }

        // Valida también la duración máxima y evalúa el horario en la zona del estacionamiento.
        OperatingCheck operating = checkOperating.check(parking, startAt, endAt);
        if (!operating.operating()) {
            throw new ParkingNotOperatingException(operating.reason());
        }
        if (spaceOccupancy.findOccupiedSpaceIds(parking.getId(), startAt, endAt).contains(space.getId())) {
            throw new SpaceNotAvailableException();
        }

        PricingTerms terms = new PricingTerms(
                type,
                space.getHourlyRate(),
                space.getDailyRate(),
                // El paquete nocturno solo aplica cuando se elige explícitamente la modalidad OVERNIGHT.
                type == ReservationType.OVERNIGHT ? parking.getPricing().nightPackage() : null,
                ZoneId.of(parking.getTimezone())
        );
        return new ReservationQuote(
                type, startAt, endAt, terms, parking.getPricing().currency(), PricingPolicy.total(terms, startAt, endAt));
    }
}
