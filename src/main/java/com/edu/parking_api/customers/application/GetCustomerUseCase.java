package com.edu.parking_api.customers.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.customers.application.dto.CustomerDetails;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.CustomerPermissions;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.vehicles.application.CustomerVehicleRegistry;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetCustomerUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final CustomerLookup customerLookup;
    private final CustomerVehicleRegistry vehicleRegistry;

    public GetCustomerUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            CustomerLookup customerLookup,
            CustomerVehicleRegistry vehicleRegistry) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.customerLookup = customerLookup;
        this.vehicleRegistry = vehicleRegistry;
    }

    public CustomerDetails execute(UUID actorId, UUID companyId, UUID customerId) {
        permissionGuard.require(actorId, companyId, CustomerPermissions.VIEW);
        companyLookup.requireExists(companyId);

        Customer customer = customerLookup.get(customerId, companyId);
        return new CustomerDetails(customer, vehicleRegistry.listOfCustomer(customer.getId()));
    }
}
