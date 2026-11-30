package com.edu.parking_api.customers.application;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.common.Paging;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.customers.application.dto.CustomerDetails;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.CustomerPermissions;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Búsqueda del mostrador: por placa, por documento o el listado de la empresa. La placa tiene
 * prioridad sobre el documento; sin ninguno de los dos se pagina el listado completo.
 */
@Service
public class SearchCustomersUseCase {

    private final CompanyPermissionGuard permissionGuard;
    private final CompanyLookup companyLookup;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;

    public SearchCustomersUseCase(
            CompanyPermissionGuard permissionGuard,
            CompanyLookup companyLookup,
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository) {
        this.permissionGuard = permissionGuard;
        this.companyLookup = companyLookup;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
    }

    public PageResult<CustomerDetails> execute(
            UUID actorId,
            UUID companyId,
            DocumentType documentType,
            String documentNumber,
            String licensePlate,
            int page,
            int size) {
        permissionGuard.require(actorId, companyId, CustomerPermissions.VIEW);
        companyLookup.requireExists(companyId);

        int safePage = Paging.page(page);
        int safeSize = Paging.size(size);

        PageResult<Customer> customers;
        if (hasText(licensePlate)) {
            customers = single(findByPlate(companyId, licensePlate), safePage, safeSize);
        } else if (hasText(documentNumber)) {
            DocumentType type = documentType == null ? DocumentType.DNI : documentType;
            customers = single(
                    customerRepository.findByCompanyIdAndDocument(
                            companyId, type, DocumentType.normalize(documentNumber)),
                    safePage,
                    safeSize);
        } else {
            customers = customerRepository.findByCompanyId(companyId, safePage, safeSize);
        }
        return withVehicles(customers);
    }

    private Optional<Customer> findByPlate(UUID companyId, String licensePlate) {
        return vehicleRepository
                .findByCompanyIdAndCustomerOwnedLicensePlate(companyId, Vehicle.normalizePlate(licensePlate))
                .flatMap(vehicle -> customerRepository.findByIdAndCompanyId(vehicle.getCustomerId(), companyId));
    }

    private static PageResult<Customer> single(Optional<Customer> customer, int page, int size) {
        // Una búsqueda exacta devuelve a lo sumo un cliente, y solo en la primera página.
        List<Customer> items = page == 0 ? customer.stream().toList() : List.of();
        return new PageResult<>(items, page, size, customer.isPresent() ? 1 : 0);
    }

    private PageResult<CustomerDetails> withVehicles(PageResult<Customer> customers) {
        List<UUID> ids = customers.items().stream().map(Customer::getId).toList();
        Map<UUID, List<Vehicle>> vehiclesByCustomer = vehicleRepository.findByCustomerIdIn(ids).stream()
                .collect(Collectors.groupingBy(Vehicle::getCustomerId));
        return customers.map(customer ->
                new CustomerDetails(customer, vehiclesByCustomer.getOrDefault(customer.getId(), List.of())));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
