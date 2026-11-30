package com.edu.parking_api.customers.application.dto;

import java.util.UUID;

public record UpdateCustomerCommand(UUID companyId, UUID customerId, CustomerData customer) {}
