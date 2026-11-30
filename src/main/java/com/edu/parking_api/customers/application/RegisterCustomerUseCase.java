package com.edu.parking_api.customers.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.customers.application.dto.CustomerDetails;
import com.edu.parking_api.customers.application.dto.RegisterCustomerCommand;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.CustomerPermissions;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.vehicles.application.CustomerVehicleRegistry;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class RegisterCustomerUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final CustomerOnboarding customerOnboarding;
    private final CustomerVehicleRegistry vehicleRegistry;

    public RegisterCustomerUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            CustomerOnboarding customerOnboarding,
            CustomerVehicleRegistry vehicleRegistry) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.customerOnboarding = customerOnboarding;
        this.vehicleRegistry = vehicleRegistry;
    }

    // Cliente y vehículo se guardan juntos: si el vehículo falla, el cliente no queda a medias.
    @Transactional
    public CustomerDetails execute(UUID actorId, RegisterCustomerCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, CustomerPermissions.CREATE);
        companyLookup.requireActive(companyId);

        Customer customer = customerOnboarding.register(companyId, command.customer());
        List<Vehicle> vehicles = command.vehicle() == null
                ? List.of()
                : List.of(vehicleRegistry.register(companyId, customer.getId(), command.vehicle()));
        return new CustomerDetails(customer, vehicles);
    }
}
