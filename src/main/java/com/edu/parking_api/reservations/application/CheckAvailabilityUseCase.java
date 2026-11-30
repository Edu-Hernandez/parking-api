package com.edu.parking_api.reservations.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.parkings.application.ParkingLookup;
import com.edu.parking_api.parkings.domain.exception.ParkingNotFoundException;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.reservations.application.dto.AvailabilityResult;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import com.edu.parking_api.schedules.application.CheckOperatingUseCase;
import com.edu.parking_api.schedules.application.dto.OperatingCheck;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Plazas que se pueden reservar en un intervalo. Es una consulta de cara al cliente: cualquier usuario
 * autenticado puede hacerla, por eso solo expone datos no sensibles de las plazas.
 *
 * <p>Una plaza está disponible si el estacionamiento opera de forma continua en todo el intervalo
 * (según su zona horaria), la plaza está habilitada (AVAILABLE, el estado administrativo) y no tiene
 * reservas en estados bloqueantes que se solapen con el intervalo.
 */
@Service
public class CheckAvailabilityUseCase {

    private final ParkingLookup parkingLookup;
    private final CompanyLookup companyLookup;
    private final CheckOperatingUseCase checkOperating;
    private final ParkingSpaceRepository spaceRepository;
    private final SpaceOccupancy spaceOccupancy;

    public CheckAvailabilityUseCase(
            ParkingLookup parkingLookup,
            CompanyLookup companyLookup,
            CheckOperatingUseCase checkOperating,
            ParkingSpaceRepository spaceRepository,
            SpaceOccupancy spaceOccupancy) {
        this.parkingLookup = parkingLookup;
        this.companyLookup = companyLookup;
        this.checkOperating = checkOperating;
        this.spaceRepository = spaceRepository;
        this.spaceOccupancy = spaceOccupancy;
    }

    /** spaceType null no filtra por tipo. */
    public AvailabilityResult execute(UUID parkingId, SpaceType spaceType, Instant from, Instant to) {
        Parking parking = parkingLookup.getById(parkingId);
        // Los estacionamientos de una empresa que no está activa no se ofrecen: responden como inexistentes.
        if (companyLookup.get(parking.getCompanyId()).getStatus() != CompanyStatus.ACTIVE) {
            throw new ParkingNotFoundException();
        }

        // Valida el intervalo (inicio < fin, máximo 31 días) y evalúa el horario en la zona del estacionamiento.
        OperatingCheck operating = checkOperating.check(parking, from, to);
        if (!operating.operating()) {
            return new AvailabilityResult(
                    parking.getId(), from, to, false, operating.reason(), operating.timezone(), List.of());
        }

        List<ParkingSpace> enabled = spaceRepository.findAllByParkingId(parking.getId(), SpaceStatus.AVAILABLE, spaceType);
        Set<UUID> occupied = spaceOccupancy.findOccupiedSpaceIds(parking.getId(), from, to);
        List<ParkingSpace> free = enabled.stream()
                .filter(space -> !occupied.contains(space.getId()))
                .toList();

        return new AvailabilityResult(parking.getId(), from, to, true, null, operating.timezone(), free);
    }
}
