package com.edu.parking_api.customers.application;

import com.edu.parking_api.customers.application.dto.CustomerData;
import com.edu.parking_api.customers.domain.exception.DuplicateCustomerDocumentException;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Registro de un cliente nuevo, compartido por el alta directa y por la reserva de mostrador que
 * da de alta al cliente en el mismo paso. No autoriza: quien lo usa ya comprobó el permiso.
 */
@Component
public class CustomerOnboarding {

    private final CustomerRepository customerRepository;

    public CustomerOnboarding(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public Customer register(UUID companyId, CustomerData data) {
        // Se valida y normaliza el documento antes de consultar la unicidad.
        Customer customer = Customer.register(
                companyId,
                data.documentType(),
                data.documentNumber(),
                data.firstName(),
                data.lastName(),
                data.phone(),
                data.email()
        );
        if (customerRepository.findByCompanyIdAndDocument(
                companyId, customer.getDocumentType(), customer.getDocumentNumber()).isPresent()) {
            throw new DuplicateCustomerDocumentException();
        }
        return customerRepository.save(customer);
    }
}
