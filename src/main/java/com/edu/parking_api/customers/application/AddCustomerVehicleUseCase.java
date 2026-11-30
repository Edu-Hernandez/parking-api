package com.edu.parking_api.customers.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.CustomerPermissions;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.vehicles.application.CustomerVehicleRegistry;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Añade un vehículo a un cliente existente, por ejemplo cuando llega con otro auto. */
@Service
public class AddCustomerVehicleUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final CustomerLookup customerLookup;
    private final CustomerVehicleRegistry vehicleRegistry;

    public AddCustomerVehicleUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            CustomerLookup customerLookup,
            CustomerVehicleRegistry vehicleRegistry) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.customerLookup = customerLookup;
        this.vehicleRegistry = vehicleRegistry;
    }

    public Vehicle execute(UUID actorId, UUID companyId, UUID customerId, RegisterVehicleCommand command) {
        permissionGuard.require(actorId, companyId, CustomerPermissions.CREATE);
        companyLookup.requireActive(companyId);

        Customer customer = customerLookup.get(customerId, companyId);
        return vehicleRegistry.register(companyId, customer.getId(), command);
    }
}
