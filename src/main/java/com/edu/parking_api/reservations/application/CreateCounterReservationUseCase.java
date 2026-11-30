package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.customers.application.CustomerLookup;
import com.edu.parking_api.customers.application.CustomerOnboarding;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.reservations.application.dto.CounterReservationCommand;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.application.dto.ReservationPlace;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.model.ReservationPermissions;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import com.edu.parking_api.spaces.domain.exception.ParkingSpaceNotFoundException;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import com.edu.parking_api.vehicles.application.CustomerVehicleRegistry;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Reserva registrada por un operador en el mostrador: busca o da de alta al cliente y su vehículo, calcula
 * el importe, reserva la plaza y, si se indica, registra el cobro.
 *
 * <p>Todo ocurre en una transacción: si la plaza se ocupa mientras tanto, o falla cualquier paso, no queda
 * un cliente o un vehículo a medias.
 */
@Service
public class CreateCounterReservationUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingSpaceRepository spaceRepository;
    private final CustomerLookup customerLookup;
    private final CustomerOnboarding customerOnboarding;
    private final CustomerVehicleRegistry vehicleRegistry;
    private final ReservationQuoter quoter;
    private final ReservationRepository reservationRepository;
    private final Clock clock;

    public CreateCounterReservationUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingSpaceRepository spaceRepository,
            CustomerLookup customerLookup,
            CustomerOnboarding customerOnboarding,
            CustomerVehicleRegistry vehicleRegistry,
            ReservationQuoter quoter,
            ReservationRepository reservationRepository,
            Clock clock) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.spaceRepository = spaceRepository;
        this.customerLookup = customerLookup;
        this.customerOnboarding = customerOnboarding;
        this.vehicleRegistry = vehicleRegistry;
        this.quoter = quoter;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
    }

    @Transactional
    public ReservationDetails execute(UUID actorId, CounterReservationCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, ReservationPermissions.CREATE);
        if (command.payment() != null) {
            permissionGuard.require(actorId, companyId, ReservationPermissions.REGISTER_PAYMENT);
        }
        companyLookup.requireActive(companyId);
        validateShape(command);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);
        ParkingSpace space = spaceRepository.findByIdAndParkingId(command.spaceId(), parking.getId())
                .orElseThrow(ParkingSpaceNotFoundException::new);

        // Lecturas primero: nada se escribe hasta saber que la plaza se puede reservar.
        Customer existingCustomer = command.customerId() == null
                ? null
                : customerLookup.get(command.customerId(), companyId);
        Vehicle existingVehicle = command.vehicleId() == null || existingCustomer == null
                ? null
                : vehicleRegistry.getOfCustomer(command.vehicleId(), existingCustomer.getId());
        VehicleType vehicleType = existingVehicle != null
                ? existingVehicle.getVehicleType()
                : command.newVehicle().vehicleType();

        Instant now = clock.instant();
        Instant startAt = command.checkInNow() ? now : command.startAt();
        ReservationQuote quote = quoter.quote(parking, space, vehicleType, command.type(), startAt, command.endAt());

        Customer customer = existingCustomer != null
                ? existingCustomer
                : customerOnboarding.register(companyId, command.newCustomer());
        Vehicle vehicle = existingVehicle != null
                ? existingVehicle
                : vehicleRegistry.register(companyId, customer.getId(), command.newVehicle());

        Reservation reservation = Reservation.bookAtCounter(
                customer.getId(), space.getId(), vehicle, quote, command.checkInNow(), now);
        if (command.payment() != null) {
            reservation.registerPayment(
                    command.payment().amount() != null ? command.payment().amount() : reservation.getTotalAmount(),
                    command.payment().method(),
                    now);
        }
        return new ReservationDetails(
                reservationRepository.save(reservation), customer, ReservationPlace.of(parking, space));
    }

    /** Combinaciones de datos que la petición no puede traer: se rechazan antes de tocar la base. */
    private static void validateShape(CounterReservationCommand command) {
        if ((command.customerId() == null) == (command.newCustomer() == null)) {
            throw new InvalidInputException("Indique el cliente existente (customerId) o los datos de un cliente nuevo");
        }
        if ((command.vehicleId() == null) == (command.newVehicle() == null)) {
            throw new InvalidInputException("Indique el vehículo existente (vehicleId) o los datos de un vehículo nuevo");
        }
        if (command.newCustomer() != null && command.vehicleId() != null) {
            throw new InvalidInputException("Un cliente nuevo no tiene vehículos registrados: indique los datos del vehículo");
        }
        if (command.checkInNow() && command.startAt() != null) {
            throw new InvalidInputException("Con ingreso inmediato el inicio es la hora actual y no se indica");
        }
        if (!command.checkInNow() && command.startAt() == null) {
            throw new InvalidInputException("El inicio de la reserva es obligatorio");
        }
    }
}
