package com.edu.parking_api.customers.domain.model;

import com.edu.parking_api.exception.InvalidInputException;

import java.util.regex.Pattern;

/**
 * Tipos de documento con los que se identifica a un cliente de mostrador. Cada tipo conoce el
 * formato de su número, de modo que añadir otro es una línea más.
 */
public enum DocumentType {

    DNI("^[0-9]{8}$", "El DNI debe tener 8 dígitos"),
    CE("^[A-Z0-9]{9,12}$", "El carné de extranjería debe tener entre 9 y 12 letras o dígitos"),
    PASSPORT("^[A-Z0-9]{6,12}$", "El pasaporte debe tener entre 6 y 12 letras o dígitos");

    private final Pattern format;
    private final String errorMessage;

    DocumentType(String format, String errorMessage) {
        this.format = Pattern.compile(format);
        this.errorMessage = errorMessage;
    }

    /** Quita espacios y guiones y pasa a mayúsculas. No valida: sirve también para buscar. */
    public static String normalize(String documentNumber) {
        if (documentNumber == null) {
            return "";
        }
        return documentNumber.replaceAll("[\\s-]", "").toUpperCase();
    }

    /** Devuelve el número normalizado o lanza {@link InvalidInputException} si no cumple el formato. */
    public String validate(String documentNumber) {
        String normalized = normalize(documentNumber);
        if (normalized.isEmpty()) {
            throw new InvalidInputException("El número de documento es obligatorio");
        }
        if (!format.matcher(normalized).matches()) {
            throw new InvalidInputException(errorMessage);
        }
        return normalized;
    }
}
