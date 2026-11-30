package com.edu.parking_api.customers.application;

import com.edu.parking_api.customers.domain.exception.CustomerNotFoundException;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.repository.CustomerRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Carga un cliente dentro de su empresa, siempre después de autorizar al actor. Un cliente de otra
 * empresa responde como inexistente.
 */
@Component
public class CustomerLookup {

    private final CustomerRepository customerRepository;

    public CustomerLookup(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public Customer get(UUID customerId, UUID companyId) {
        return customerRepository.findByIdAndCompanyId(customerId, companyId)
                .orElseThrow(CustomerNotFoundException::new);
    }
}
