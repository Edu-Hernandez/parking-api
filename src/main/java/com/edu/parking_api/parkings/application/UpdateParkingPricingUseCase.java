package com.edu.parking_api.parkings.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.parkings.application.dto.UpdateParkingPricingCommand;
import com.edu.parking_api.parkings.domain.model.Parking;
import com.edu.parking_api.parkings.domain.model.ParkingPermissions;
import com.edu.parking_api.parkings.domain.repository.ParkingRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Cambia la moneda y el paquete nocturno. No afecta a reservas existentes: cada reserva conserva
 * las tarifas con las que se calculó su importe.
 */
@Service
public class UpdateParkingPricingUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final ParkingLookup parkingLookup;
    private final ParkingRepository parkingRepository;

    public UpdateParkingPricingUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            ParkingLookup parkingLookup,
            ParkingRepository parkingRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.parkingLookup = parkingLookup;
        this.parkingRepository = parkingRepository;
    }

    public Parking execute(UUID actorId, UpdateParkingPricingCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, ParkingPermissions.UPDATE);
        companyLookup.requireActive(companyId);

        Parking parking = parkingLookup.get(command.parkingId(), companyId);
        parking.updatePricing(
                command.currency(),
                command.nightRate(),
                command.nightStart(),
                command.nightEnd()
        );
        return parkingRepository.save(parking);
    }
}
