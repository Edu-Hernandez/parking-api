package com.edu.parking_api.customers.application.dto;

import com.edu.parking_api.customers.domain.model.DocumentType;

/** Datos básicos de un cliente: los mismos para el alta y la edición. */
public record CustomerData(
        DocumentType documentType,
        String documentNumber,
        String firstName,
        String lastName,
        String phone,
        String email
) {}
