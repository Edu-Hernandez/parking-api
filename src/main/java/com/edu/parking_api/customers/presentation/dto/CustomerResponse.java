package com.edu.parking_api.customers.presentation.dto;

import com.edu.parking_api.customers.application.dto.CustomerDetails;
import com.edu.parking_api.customers.domain.model.Customer;
import com.edu.parking_api.customers.domain.model.DocumentType;
import com.edu.parking_api.vehicles.presentation.dto.VehicleResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        UUID companyId,
        DocumentType documentType,
        String documentNumber,
        String firstName,
        String lastName,
        String phone,
        String email,
        List<VehicleResponse> vehicles,
        Instant createdAt,
        Instant updatedAt
) {

    public static CustomerResponse from(CustomerDetails details) {
        Customer customer = details.customer();
        return new CustomerResponse(
                customer.getId(),
                customer.getCompanyId(),
                customer.getDocumentType(),
                customer.getDocumentNumber(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getPhone(),
                customer.getEmail(),
                details.vehicles().stream().map(VehicleResponse::from).toList(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}
