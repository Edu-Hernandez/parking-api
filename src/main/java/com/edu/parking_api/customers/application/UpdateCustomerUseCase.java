package com.edu.parking_api.customers.application;

import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.customers.application.dto.CustomerData;
import com.edu.parking_api.customers.application.dto.CustomerDetails;
import com.edu.parking_api.customers.application.dto.UpdateCustomerCommand;
import com.edu.parking_api.customers.domain.exception.DuplicateCustomerDocumentException;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.CustomerPermissions;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.vehicles.application.CustomerVehicleRegistry;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UpdateCustomerUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final CustomerLookup customerLookup;
    private final CustomerRepository customerRepository;
    private final CustomerVehicleRegistry vehicleRegistry;

    public UpdateCustomerUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            CustomerLookup customerLookup,
            CustomerRepository customerRepository,
            CustomerVehicleRegistry vehicleRegistry) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.customerLookup = customerLookup;
        this.customerRepository = customerRepository;
        this.vehicleRegistry = vehicleRegistry;
    }

    public CustomerDetails execute(UUID actorId, UpdateCustomerCommand command) {
        UUID companyId = command.companyId();
        permissionGuard.require(actorId, companyId, CustomerPermissions.UPDATE);
        companyLookup.requireActive(companyId);

        Customer customer = customerLookup.get(command.customerId(), companyId);
        CustomerData data = command.customer();
        customer.updateDetails(
                data.documentType(),
                data.documentNumber(),
                data.firstName(),
                data.lastName(),
                data.phone(),
                data.email()
        );
        // El documento ya está normalizado: se comprueba que no pertenezca a otro cliente.
        customerRepository.findByCompanyIdAndDocument(
                        companyId, customer.getDocumentType(), customer.getDocumentNumber())
                .filter(other -> !other.getId().equals(customer.getId()))
                .ifPresent(other -> {
                    throw new DuplicateCustomerDocumentException();
                });

        Customer saved = customerRepository.save(customer);
        return new CustomerDetails(saved, vehicleRegistry.listOfCustomer(saved.getId()));
    }
}
