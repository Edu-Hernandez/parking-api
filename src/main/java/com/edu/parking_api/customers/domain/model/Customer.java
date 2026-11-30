package com.edu.parking_api.customers.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Persona atendida en el mostrador de una empresa, sin cuenta en la plataforma. Pertenece a una
 * sola empresa y se identifica dentro de ella por su documento.
 */
public class Customer {

    static final int MAX_NAME_LENGTH = 100;
    static final int MAX_PHONE_LENGTH = 30;
    static final int MIN_PHONE_DIGITS = 7;
    static final int MAX_PHONE_DIGITS = 20;
    static final int MAX_EMAIL_LENGTH = 255;

    private static final Pattern PHONE_FORMAT = Pattern.compile("^\\+?[0-9 ()\\-]+$");
    private static final Pattern EMAIL_FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private UUID id;
    private UUID companyId;
    private DocumentType documentType;
    private String documentNumber;
    private String firstName;
    private String lastName;
    private String phone;
    private String email;
    private Instant createdAt;
    private Instant updatedAt;

    private Customer() {}

    public static Customer register(
            UUID companyId,
            DocumentType documentType,
            String documentNumber,
            String firstName,
            String lastName,
            String phone,
            String email) {
        if (companyId == null) {
            throw new InvalidInputException("La empresa es obligatoria");
        }
        Customer customer = new Customer();
        customer.companyId = companyId;
        customer.applyDetails(documentType, documentNumber, firstName, lastName, phone, email);
        return customer;
    }

    public static Customer reconstitute(
            UUID id,
            UUID companyId,
            DocumentType documentType,
            String documentNumber,
            String firstName,
            String lastName,
            String phone,
            String email,
            Instant createdAt,
            Instant updatedAt) {
        Customer customer = new Customer();
        customer.id = id;
        customer.companyId = companyId;
        customer.documentType = documentType;
        customer.documentNumber = documentNumber;
        customer.firstName = firstName;
        customer.lastName = lastName;
        customer.phone = phone;
        customer.email = email;
        customer.createdAt = createdAt;
        customer.updatedAt = updatedAt;
        return customer;
    }

    public void updateDetails(
            DocumentType documentType,
            String documentNumber,
            String firstName,
            String lastName,
            String phone,
            String email) {
        applyDetails(documentType, documentNumber, firstName, lastName, phone, email);
    }

    public boolean belongsTo(UUID candidateCompanyId) {
        return companyId.equals(candidateCompanyId);
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    private void applyDetails(
            DocumentType documentType,
            String documentNumber,
            String firstName,
            String lastName,
            String phone,
            String email) {
        if (documentType == null) {
            throw new InvalidInputException("El tipo de documento es obligatorio");
        }
        this.documentType = documentType;
        this.documentNumber = documentType.validate(documentNumber);
        this.firstName = requiredName(firstName, "El nombre");
        this.lastName = requiredName(lastName, "El apellido");
        this.phone = validatedPhone(phone);
        this.email = validatedEmail(email);
    }

    private static String requiredName(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException(label + " es obligatorio");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new InvalidInputException(label + " no puede tener más de " + MAX_NAME_LENGTH + " caracteres");
        }
        return trimmed;
    }

    private static String validatedPhone(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidInputException("El teléfono es obligatorio");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_PHONE_LENGTH || !PHONE_FORMAT.matcher(trimmed).matches()) {
            throw new InvalidInputException("El teléfono no tiene un formato válido");
        }
        long digits = trimmed.chars().filter(Character::isDigit).count();
        if (digits < MIN_PHONE_DIGITS || digits > MAX_PHONE_DIGITS) {
            throw new InvalidInputException(
                    "El teléfono debe tener entre " + MIN_PHONE_DIGITS + " y " + MAX_PHONE_DIGITS + " dígitos");
        }
        return trimmed;
    }

    private static String validatedEmail(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_EMAIL_LENGTH || !EMAIL_FORMAT.matcher(normalized).matches()) {
            throw new InvalidInputException("El email no tiene un formato válido");
        }
        return normalized;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public DocumentType getDocumentType() {
        return documentType;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
