package com.edu.parking_api.customers.domain.model;

import com.edu.parking_api.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CustomerTest {

    private final UUID companyId = UUID.randomUUID();

    @Test
    void registersWithNormalizedData() {
        Customer customer = Customer.register(
                companyId, DocumentType.DNI, " 4512 3678 ", "  Ana ", " Pérez ", " +51 999 888 777 ", "  ANA@Mail.COM ");

        assertEquals("45123678", customer.getDocumentNumber());
        assertEquals("Ana", customer.getFirstName());
        assertEquals("Pérez", customer.getLastName());
        assertEquals("+51 999 888 777", customer.getPhone());
        assertEquals("ana@mail.com", customer.getEmail());
        assertEquals("Ana Pérez", customer.fullName());
        assertTrue(customer.belongsTo(companyId));
        assertFalse(customer.belongsTo(UUID.randomUUID()));
    }

    @Test
    void emailIsOptional() {
        assertNull(register(DocumentType.DNI, "45123678", "999888777", null).getEmail());
        assertNull(register(DocumentType.DNI, "45123678", "999888777", "   ").getEmail());
    }

    @Test
    void validatesTheDocumentFormatOfEachType() {
        assertThrows(InvalidInputException.class, () -> register(DocumentType.DNI, "1234567", "999888777", null));
        assertThrows(InvalidInputException.class, () -> register(DocumentType.DNI, "1234567A", "999888777", null));
        assertThrows(InvalidInputException.class, () -> register(DocumentType.CE, "12345678", "999888777", null));
        assertThrows(InvalidInputException.class, () -> register(DocumentType.PASSPORT, "AB12", "999888777", null));

        assertEquals("001234567", register(DocumentType.CE, "001-234 567", "999888777", null).getDocumentNumber());
        assertEquals("AB123456", register(DocumentType.PASSPORT, "ab123456", "999888777", null).getDocumentNumber());
    }

    @Test
    void rejectsMissingOrInvalidData() {
        assertThrows(InvalidInputException.class, () -> register(DocumentType.DNI, " ", "999888777", null));
        assertThrows(InvalidInputException.class, () -> register(DocumentType.DNI, "45123678", " ", null));
        assertThrows(InvalidInputException.class, () -> register(DocumentType.DNI, "45123678", "abc", null));
        assertThrows(InvalidInputException.class, () -> register(DocumentType.DNI, "45123678", "12345", null));
        assertThrows(InvalidInputException.class, () -> register(DocumentType.DNI, "45123678", "999888777", "sin-arroba"));
        assertThrows(InvalidInputException.class, () -> register(null, "45123678", "999888777", null));
        assertThrows(InvalidInputException.class, () -> Customer.register(
                companyId, DocumentType.DNI, "45123678", " ", "Pérez", "999888777", null));
        assertThrows(InvalidInputException.class, () -> Customer.register(
                companyId, DocumentType.DNI, "45123678", "Ana", "x".repeat(101), "999888777", null));
        assertThrows(InvalidInputException.class, () -> Customer.register(
                null, DocumentType.DNI, "45123678", "Ana", "Pérez", "999888777", null));
    }

    @Test
    void updateReplacesTheDetailsAndValidatesThemAgain() {
        Customer customer = register(DocumentType.DNI, "45123678", "999888777", null);

        customer.updateDetails(DocumentType.CE, "001234567", "Luis", "Rojas", "988777666", "luis@mail.com");

        assertEquals(DocumentType.CE, customer.getDocumentType());
        assertEquals("001234567", customer.getDocumentNumber());
        assertEquals("Luis Rojas", customer.fullName());
        assertThrows(InvalidInputException.class, () ->
                customer.updateDetails(DocumentType.DNI, "bad", "Luis", "Rojas", "988777666", null));
    }

    @Test
    void normalizeIsLenientSoSearchesDoNotFail() {
        assertEquals("", DocumentType.normalize(null));
        assertEquals("AB-1".replace("-", ""), DocumentType.normalize(" ab-1 "));
    }

    private Customer register(DocumentType type, String number, String phone, String email) {
        return Customer.register(companyId, type, number, "Ana", "Pérez", phone, email);
    }
}
