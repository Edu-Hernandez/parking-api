package com.edu.parking_api.customers.infrastructure.persistence;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import com.edu.parking_api.support.DbSeeder;
import com.edu.parking_api.vehicles.domain.model.Vehicle;
import com.edu.parking_api.vehicles.domain.model.VehicleType;
import com.edu.parking_api.vehicles.domain.repository.VehicleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import jakarta.persistence.PersistenceException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprueba contra PostgreSQL el mapeo de clientes y las reglas de unicidad de documentos y placas
 * entre vehículos de usuarios y de clientes. Todo se revierte al terminar cada prueba.
 */
@SpringBootTest
@Transactional
class CustomerPersistenceTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private EntityManager entityManager;

    private DbSeeder seeder;
    private UUID companyId;

    @BeforeEach
    void setUp() {
        seeder = new DbSeeder(entityManager);
        companyId = seeder.company();
    }

    @Test
    void savesAndFindsACustomerInsideItsCompany() {
        Customer saved = customerRepository.save(customer(companyId, "45123678", "Ana"));

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getId(), customerRepository.findByIdAndCompanyId(saved.getId(), companyId).orElseThrow().getId());
        assertEquals(saved.getId(), customerRepository
                .findByCompanyIdAndDocument(companyId, DocumentType.DNI, "45123678").orElseThrow().getId());
        assertTrue(customerRepository.findByIdAndCompanyId(saved.getId(), seeder.company()).isEmpty());
    }

    @Test
    void theSameDocumentIsAllowedInAnotherCompanyButNotInTheSameOne() {
        customerRepository.save(customer(companyId, "45123678", "Ana"));
        UUID otherCompany = seeder.company();

        assertDoesNotThrow(() -> customerRepository.save(customer(otherCompany, "45123678", "Ana")));

        assertThrows(PersistenceException.class, () -> {
            customerRepository.save(customer(companyId, "45123678", "Luis"));
            entityManager.flush();
        });
    }

    @Test
    void listsCompanyCustomersSortedByName() {
        customerRepository.save(customer(companyId, "11111111", "Zoe"));
        customerRepository.save(customer(companyId, "22222222", "Ana"));
        customerRepository.save(customer(seeder.company(), "33333333", "Otro"));

        PageResult<Customer> page = customerRepository.findByCompanyId(companyId, 0, 10);

        assertEquals(2, page.totalItems());
        assertEquals(List.of("Ana", "Zoe"), page.items().stream().map(customer -> customer.getFirstName()).toList());
    }

    @Test
    void customerVehiclesArePerCompanyAndIndependentFromUserVehicles() {
        Customer owner = customerRepository.save(customer(companyId, "45123678", "Ana"));
        UUID otherCompany = seeder.company();
        Customer otherOwner = customerRepository.save(customer(otherCompany, "99999999", "Luis"));

        Vehicle mine = vehicleRepository.save(Vehicle.registerForCustomer(
                owner.getId(), companyId, "ABC123", VehicleType.CAR, "Toyota", null, null));
        // El mismo auto en otra empresa y como vehículo de un usuario no chocan con el anterior.
        vehicleRepository.save(Vehicle.registerForCustomer(
                otherOwner.getId(), otherCompany, "ABC123", VehicleType.CAR, null, null, null));
        vehicleRepository.save(Vehicle.register(seeder.user(), "ABC123", VehicleType.CAR, null, null, null));
        entityManager.flush();

        Vehicle found = vehicleRepository.findByCompanyIdAndCustomerOwnedLicensePlate(companyId, "ABC123").orElseThrow();
        assertEquals(mine.getId(), found.getId());
        assertEquals(owner.getId(), found.getCustomerId());
        assertEquals(companyId, found.getCompanyId());
        assertNull(found.getUserId());
        assertEquals(List.of(mine.getId()),
                vehicleRepository.findByCustomerId(owner.getId()).stream().map(vehicle -> vehicle.getId()).toList());
        assertEquals(1, vehicleRepository.findByCustomerIdIn(List.of(owner.getId())).size());
        assertTrue(vehicleRepository.findByIdAndCustomerId(mine.getId(), otherOwner.getId()).isEmpty());
        assertTrue(vehicleRepository.findByCompanyIdAndCustomerOwnedLicensePlate(seeder.company(), "ABC123").isEmpty());
    }

    @Test
    void aPlateCannotRepeatAmongTheVehiclesOfOneCompany() {
        Customer first = customerRepository.save(customer(companyId, "11111111", "Ana"));
        Customer second = customerRepository.save(customer(companyId, "22222222", "Luis"));
        vehicleRepository.save(Vehicle.registerForCustomer(
                first.getId(), companyId, "ABC123", VehicleType.CAR, null, null, null));

        assertThrows(PersistenceException.class, () -> {
            vehicleRepository.save(Vehicle.registerForCustomer(
                    second.getId(), companyId, "abc123", VehicleType.CAR, null, null, null));
            entityManager.flush();
        });
    }

    @Test
    void aUserPlateStaysUniqueAcrossThePlatform() {
        vehicleRepository.save(Vehicle.register(seeder.user(), "ABC123", VehicleType.CAR, null, null, null));

        assertThrows(PersistenceException.class, () -> {
            vehicleRepository.save(Vehicle.register(seeder.user(), "ABC123", VehicleType.CAR, null, null, null));
            entityManager.flush();
        });
    }

    @Test
    void theDatabaseRejectsAVehicleWithACustomerOfAnotherCompany() {
        Customer owner = customerRepository.save(customer(companyId, "45123678", "Ana"));

        assertThrows(PersistenceException.class, () -> {
            vehicleRepository.save(Vehicle.registerForCustomer(
                    owner.getId(), seeder.company(), "ABC123", VehicleType.CAR, null, null, null));
            entityManager.flush();
        });
    }

    private static Customer customer(UUID company, String document, String firstName) {
        return Customer.register(company, DocumentType.DNI, document, firstName, "Pérez", "999888777", null);
    }
}
