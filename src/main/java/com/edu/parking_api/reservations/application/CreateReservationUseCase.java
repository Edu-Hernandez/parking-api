package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.reservations.application.dto.CreateReservationCommand;
import com.edu.parking_api.reservations.application.dto.ReservationDetails;
import com.edu.parking_api.reservations.application.dto.ReservationPlace;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.pricing.ReservationQuote;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import com.edu.parking_api.spaces.domain.exception.ParkingSpaceNotFoundException;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import com.edu.parking_api.vehicles.domain.exception.VehicleNotFoundException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Reserva de autoservicio: un usuario reserva una plaza para uno de sus vehículos. No hay permisos por
 * empresa; la reserva queda confirmada y a nombre del usuario autenticado.
 */
@Service
public class CreateReservationUseCase {

    private final ParkingLookup parkingLookup;
    private final CompanyLookup companyLookup;
    private final ParkingSpaceRepository spaceRepository;
    private final VehicleRepository vehicleRepository;
    private final ReservationQuoter quoter;
    private final ReservationRepository reservationRepository;

    public CreateReservationUseCase(
            ParkingLookup parkingLookup,
            CompanyLookup companyLookup,
            ParkingSpaceRepository spaceRepository,
            VehicleRepository vehicleRepository,
            ReservationQuoter quoter,
            ReservationRepository reservationRepository) {
        this.parkingLookup = parkingLookup;
        this.companyLookup = companyLookup;
        this.spaceRepository = spaceRepository;
        this.vehicleRepository = vehicleRepository;
        this.quoter = quoter;
        this.reservationRepository = reservationRepository;
    }

    public ReservationDetails execute(UUID actorId, CreateReservationCommand command) {
        Parking parking = parkingLookup.getById(command.parkingId());
        // Los estacionamientos de una empresa que no está activa no se ofrecen: responden como inexistentes.
        if (companyLookup.get(parking.getCompanyId()).getStatus() != CompanyStatus.ACTIVE) {
            throw new ParkingNotFoundException();
        }
        ParkingSpace space = spaceRepository.findByIdAndParkingId(command.spaceId(), parking.getId())
                .orElseThrow(ParkingSpaceNotFoundException::new);
        // Un vehículo de otro usuario responde como inexistente.
        Vehicle vehicle = vehicleRepository.findByIdAndUserId(command.vehicleId(), actorId)
                .orElseThrow(VehicleNotFoundException::new);

        ReservationQuote quote = quoter.quote(
                parking, space, vehicle.getVehicleType(), command.type(), command.startAt(), command.endAt());
        Reservation saved = reservationRepository.save(Reservation.bookForUser(actorId, space.getId(), vehicle, quote));
        return new ReservationDetails(saved, null, ReservationPlace.of(parking, space));
    }
}
