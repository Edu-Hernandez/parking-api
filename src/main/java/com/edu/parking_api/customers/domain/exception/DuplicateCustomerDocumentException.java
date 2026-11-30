package com.edu.parking_api.customers.domain.exception;

import com.edu.parking_api.exception.BusinessException;

public class DuplicateCustomerDocumentException extends BusinessException {

    public DuplicateCustomerDocumentException() {
        super("Ya existe un cliente con ese documento en la empresa");
    }
}
