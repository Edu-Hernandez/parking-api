package com.edu.parking_api.customers.application;

import com.edu.parking_api.auth.domain.exception.PermissionDeniedException;
import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.companies.application.CompanyLookup;
import com.edu.parking_api.companies.domain.exception.CompanyNotActiveException;
import com.edu.parking_api.companies.domain.model.CompanyStatus;
import com.edu.parking_api.companies.domain.repository.CompanyRepository;
import com.edu.parking_api.customers.application.dto.CustomerData;
import com.edu.parking_api.customers.application.dto.CustomerDetails;
import com.edu.parking_api.customers.application.dto.RegisterCustomerCommand;
import com.edu.parking_api.customers.application.dto.UpdateCustomerCommand;
import com.edu.parking_api.customers.domain.exception.CustomerNotFoundException;
import com.edu.parking_api.customers.domain.exception.DuplicateCustomerDocumentException;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.CustomerPermissions;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.members.application.CompanyPermissionGuard;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.vehicles.application.CustomerVehicleRegistry;
import com.edu.parking_api.vehicles.application.dto.RegisterVehicleCommand;
import com.edu.parking_api.vehicles.domain.exception.DuplicateLicensePlateException;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomerUseCasesTest {

    private final UUID actorId = UUID.randomUUID();
    private final UUID companyId = UUID.randomUUID();
    private final UUID customerId = UUID.randomUUID();

    private CompanyPermissionGuard guard;
    private CompanyRepository companyRepository;
    private CustomerRepository customerRepository;
    private VehicleRepository vehicleRepository;

    private RegisterCustomerUseCase register;
    private SearchCustomersUseCase search;
    private GetCustomerUseCase get;
    private UpdateCustomerUseCase update;
    private AddCustomerVehicleUseCase addVehicle;

    @BeforeEach
    void setUp() {
        guard = mock(CompanyPermissionGuard.class);
        companyRepository = mock(CompanyRepository.class);
        customerRepository = mock(CustomerRepository.class);
        vehicleRepository = mock(VehicleRepository.class);

        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.ACTIVE)));
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer customer = invocation.getArgument(0);
            return customer.getId() != null ? customer : saved(customer);
        });
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> {
            Vehicle vehicle = invocation.getArgument(0);
            return Vehicle.reconstitute(UUID.randomUUID(), null, vehicle.getCustomerId(), vehicle.getCompanyId(),
                    vehicle.getLicensePlate(), vehicle.getVehicleType(), vehicle.getBrand(), vehicle.getModel(),
                    vehicle.getColor(), Instant.now());
        });
        when(customerRepository.findByIdAndCompanyId(customerId, companyId))
                .thenReturn(Optional.of(existing()));

        CompanyLookup companyLookup = new CompanyLookup(companyRepository);
        CustomerLookup customerLookup = new CustomerLookup(customerRepository);
        CustomerOnboarding onboarding = new CustomerOnboarding(customerRepository);
        CustomerVehicleRegistry registry = new CustomerVehicleRegistry(vehicleRepository);

        register = new RegisterCustomerUseCase(guard, companyLookup, onboarding, registry);
        search = new SearchCustomersUseCase(guard, companyLookup, customerRepository, vehicleRepository);
        get = new GetCustomerUseCase(guard, companyLookup, customerLookup, registry);
        update = new UpdateCustomerUseCase(guard, companyLookup, customerLookup, customerRepository, registry);
        addVehicle = new AddCustomerVehicleUseCase(guard, companyLookup, customerLookup, registry);
    }

    @Test
    void registersTheCustomerTogetherWithItsVehicle() {
        CustomerDetails details = register.execute(actorId, new RegisterCustomerCommand(
                companyId, data("45123678"), vehicle("abc-123")));

        verify(guard).require(actorId, companyId, CustomerPermissions.CREATE);
        assertNotNull(details.customer().getId());
        assertEquals(1, details.vehicles().size());
        Vehicle vehicle = details.vehicles().getFirst();
        assertEquals("ABC123", vehicle.getLicensePlate());
        assertEquals(companyId, vehicle.getCompanyId());
        assertTrue(vehicle.isOwnedByCustomer(details.customer().getId()));
        assertNull(vehicle.getUserId());
    }

    @Test
    void registersTheCustomerWithoutVehicle() {
        CustomerDetails details = register.execute(actorId, new RegisterCustomerCommand(companyId, data("45123678"), null));

        assertTrue(details.vehicles().isEmpty());
        verifyNoInteractions(vehicleRepository);
    }

    @Test
    void rejectsADuplicateDocumentInTheSameCompany() {
        when(customerRepository.findByCompanyIdAndDocument(companyId, DocumentType.DNI, "45123678"))
                .thenReturn(Optional.of(existing()));

        assertThrows(DuplicateCustomerDocumentException.class,
                () -> register.execute(actorId, new RegisterCustomerCommand(companyId, data("45123678"), null)));

        verify(customerRepository, never()).save(any());
    }

    @Test
    void rejectsADuplicatePlateInTheSameCompanyBeforeSavingTheVehicle() {
        when(vehicleRepository.findByCompanyIdAndCustomerOwnedLicensePlate(companyId, "ABC123"))
                .thenReturn(Optional.of(vehicleOf(UUID.randomUUID(), "ABC123")));

        assertThrows(DuplicateLicensePlateException.class, () -> register.execute(actorId,
                new RegisterCustomerCommand(companyId, data("45123678"), vehicle("ABC 123"))));

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void rejectsInvalidDataWithoutSaving() {
        assertThrows(InvalidInputException.class,
                () -> register.execute(actorId, new RegisterCustomerCommand(companyId, data("123"), null)));
        assertThrows(InvalidInputException.class, () -> register.execute(actorId,
                new RegisterCustomerCommand(companyId, data("45123678"), vehicle("!"))));
    }

    @Test
    void writesRequireAnActiveCompanyAndPermission() {
        when(companyRepository.findById(companyId))
                .thenReturn(Optional.of(Fixtures.company(companyId, "Cocheras SA", CompanyStatus.SUSPENDED)));

        assertThrows(CompanyNotActiveException.class,
                () -> register.execute(actorId, new RegisterCustomerCommand(companyId, data("45123678"), null)));
        assertThrows(CompanyNotActiveException.class, () -> update.execute(actorId,
                new UpdateCustomerCommand(companyId, customerId, data("45123678"))));
        assertThrows(CompanyNotActiveException.class,
                () -> addVehicle.execute(actorId, companyId, customerId, vehicle("ABC123")));

        doThrow(new PermissionDeniedException()).when(guard).require(eq(actorId), eq(companyId), anyString());
        assertThrows(PermissionDeniedException.class, () -> get.execute(actorId, companyId, customerId));
    }

    @Test
    void searchesByPlateWithPriorityOverTheDocument() {
        Customer owner = existing();
        Vehicle vehicle = vehicleOf(customerId, "ABC123");
        when(vehicleRepository.findByCompanyIdAndCustomerOwnedLicensePlate(companyId, "ABC123"))
                .thenReturn(Optional.of(vehicle));
        when(vehicleRepository.findByCustomerIdIn(List.of(customerId))).thenReturn(List.of(vehicle));

        PageResult<CustomerDetails> result =
                search.execute(actorId, companyId, DocumentType.DNI, "99999999", "abc 123", 0, 20);

        verify(guard).require(actorId, companyId, CustomerPermissions.VIEW);
        assertEquals(1, result.totalItems());
        assertEquals(owner.getDocumentNumber(), result.items().getFirst().customer().getDocumentNumber());
        assertEquals(List.of(vehicle), result.items().getFirst().vehicles());
        verify(customerRepository, never()).findByCompanyIdAndDocument(any(), any(), any());
    }

    @Test
    void searchesByDocumentDefaultingToDni() {
        when(customerRepository.findByCompanyIdAndDocument(companyId, DocumentType.DNI, "45123678"))
                .thenReturn(Optional.of(existing()));

        PageResult<CustomerDetails> result = search.execute(actorId, companyId, null, " 4512-3678 ", null, 0, 20);

        assertEquals(1, result.items().size());
        assertTrue(result.items().getFirst().vehicles().isEmpty());
    }

    @Test
    void anUnknownPlateOrDocumentGivesAnEmptyPage() {
        PageResult<CustomerDetails> byPlate = search.execute(actorId, companyId, null, null, "ZZZ999", 0, 20);
        PageResult<CustomerDetails> byDocument = search.execute(actorId, companyId, DocumentType.CE, "001234567", null, 0, 20);
        PageResult<CustomerDetails> secondPage = search.execute(actorId, companyId, null, "45123678", null, 1, 20);

        assertTrue(byPlate.items().isEmpty());
        assertEquals(0, byPlate.totalItems());
        assertTrue(byDocument.items().isEmpty());
        assertTrue(secondPage.items().isEmpty());
    }

    @Test
    void withoutFiltersItListsTheCompanyPagedAndClampsThePaging() {
        when(customerRepository.findByCompanyId(companyId, 0, 100))
                .thenReturn(new PageResult<>(List.of(existing()), 0, 100, 1));

        PageResult<CustomerDetails> result = search.execute(actorId, companyId, null, null, null, -3, 5000);

        assertEquals(1, result.items().size());
        assertEquals(100, result.size());
    }

    @Test
    void getReturnsTheCustomerWithItsVehicles() {
        Vehicle vehicle = vehicleOf(customerId, "ABC123");
        when(vehicleRepository.findByCustomerId(customerId)).thenReturn(List.of(vehicle));

        CustomerDetails details = get.execute(actorId, companyId, customerId);

        verify(guard).require(actorId, companyId, CustomerPermissions.VIEW);
        assertEquals(List.of(vehicle), details.vehicles());
    }

    @Test
    void aCustomerOfAnotherCompanyIsNotFound() {
        UUID foreign = UUID.randomUUID();

        assertThrows(CustomerNotFoundException.class, () -> get.execute(actorId, companyId, foreign));
        assertThrows(CustomerNotFoundException.class,
                () -> addVehicle.execute(actorId, companyId, foreign, vehicle("ABC123")));
    }

    @Test
    void updateChangesTheDataUnderTheUpdatePermission() {
        CustomerDetails details = update.execute(actorId, new UpdateCustomerCommand(
                companyId, customerId,
                new CustomerData(DocumentType.DNI, "45123678", "Luis", "Rojas", "988777666", null)));

        verify(guard).require(actorId, companyId, CustomerPermissions.UPDATE);
        assertEquals("Luis Rojas", details.customer().fullName());
    }

    @Test
    void updateRejectsTheDocumentOfAnotherCustomerButAllowsKeepingItsOwn() {
        Customer other = Customer.reconstitute(UUID.randomUUID(), companyId, DocumentType.DNI, "11111111",
                "Otro", "Cliente", "999888777", null, Instant.now(), Instant.now());
        when(customerRepository.findByCompanyIdAndDocument(companyId, DocumentType.DNI, "11111111"))
                .thenReturn(Optional.of(other));
        when(customerRepository.findByCompanyIdAndDocument(companyId, DocumentType.DNI, "45123678"))
                .thenReturn(Optional.of(existing()));

        assertThrows(DuplicateCustomerDocumentException.class, () -> update.execute(actorId,
                new UpdateCustomerCommand(companyId, customerId, data("11111111"))));
        assertDoesNotThrow(() -> update.execute(actorId,
                new UpdateCustomerCommand(companyId, customerId, data("45123678"))));
    }

    @Test
    void addsAVehicleToAnExistingCustomer() {
        Vehicle vehicle = addVehicle.execute(actorId, companyId, customerId, vehicle("xyz-987"));

        verify(guard).require(actorId, companyId, CustomerPermissions.CREATE);
        assertEquals("XYZ987", vehicle.getLicensePlate());
        assertTrue(vehicle.isOwnedByCustomer(customerId));
    }

    private Customer existing() {
        return Customer.reconstitute(customerId, companyId, DocumentType.DNI, "45123678",
                "Ana", "Pérez", "999888777", null, Instant.now(), Instant.now());
    }

    private static Customer saved(Customer customer) {
        return Customer.reconstitute(UUID.randomUUID(), customer.getCompanyId(), customer.getDocumentType(),
                customer.getDocumentNumber(), customer.getFirstName(), customer.getLastName(), customer.getPhone(),
                customer.getEmail(), Instant.now(), Instant.now());
    }

    private Vehicle vehicleOf(UUID owner, String plate) {
        return Vehicle.reconstitute(UUID.randomUUID(), null, owner, companyId, plate, VehicleType.CAR,
                null, null, null, Instant.now());
    }

    private static CustomerData data(String documentNumber) {
        return new CustomerData(DocumentType.DNI, documentNumber, "Ana", "Pérez", "999888777", null);
    }

    private static RegisterVehicleCommand vehicle(String plate) {
        return new RegisterVehicleCommand(plate, VehicleType.CAR, "Toyota", null, null);
    }
}
