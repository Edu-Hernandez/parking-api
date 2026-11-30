package com.edu.parking_api.reservations.application;

import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.application.dto.ReservationPlace;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Completa reservas con su lugar (estacionamiento y plaza) y, en la vista de la empresa, con su cliente.
 * Lee en lote, así que un listado cuesta el mismo número de consultas que una sola reserva.
 */
@Component
public class ReservationDetailsAssembler {

    private final ParkingSpaceRepository spaceRepository;
    private final ParkingRepository parkingRepository;
    private final CustomerRepository customerRepository;

    public ReservationDetailsAssembler(
            ParkingSpaceRepository spaceRepository,
            ParkingRepository parkingRepository,
            CustomerRepository customerRepository) {
        this.spaceRepository = spaceRepository;
        this.parkingRepository = parkingRepository;
        this.customerRepository = customerRepository;
    }

    /** Vista del dueño: lugar, sin datos de cliente. */
    public ReservationDetails forOwner(Reservation reservation) {
        return assemble(List.of(reservation), null).getFirst();
    }

    public List<ReservationDetails> forOwner(List<Reservation> reservations) {
        return assemble(reservations, null);
    }

    /** Vista de la empresa: lugar y cliente de mostrador. */
    public ReservationDetails forCompany(Reservation reservation, UUID companyId) {
        return assemble(List.of(reservation), companyId).getFirst();
    }

    public List<ReservationDetails> forCompany(List<Reservation> reservations, UUID companyId) {
        return assemble(reservations, companyId);
    }

    // companyId null: no se cargan clientes.
    private List<ReservationDetails> assemble(List<Reservation> reservations, UUID companyId) {
        if (reservations.isEmpty()) {
            return List.of();
        }
        Map<UUID, ParkingSpace> spaces = spaceRepository
                .findAllById(reservations.stream().map(Reservation::getParkingSpaceId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ParkingSpace::getId, Function.identity()));
        Map<UUID, Parking> parkings = parkingRepository
                .findAllById(spaces.values().stream().map(ParkingSpace::getParkingId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Parking::getId, Function.identity()));

        Map<UUID, Customer> customers = Map.of();
        if (companyId != null) {
            Set<UUID> customerIds = reservations.stream()
                    .map(Reservation::getCustomerId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            customers = customerRepository.findAllByIdAndCompanyId(customerIds, companyId).stream()
                    .collect(Collectors.toMap(Customer::getId, Function.identity()));
        }

        Map<UUID, Customer> customersById = customers;
        return reservations.stream()
                .map(reservation -> {
                    ParkingSpace space = spaces.get(reservation.getParkingSpaceId());
                    Parking parking = parkings.get(space.getParkingId());
                    Customer customer = reservation.getCustomerId() == null
                            ? null
                            : customersById.get(reservation.getCustomerId());
                    return new ReservationDetails(reservation, customer, ReservationPlace.of(parking, space));
                })
                .toList();
    }
}
